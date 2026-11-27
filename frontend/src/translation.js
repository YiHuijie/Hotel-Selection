import { reactive, ref } from 'vue'

export const language = ref('zh')
export const translationState = reactive({ pending: 0, failed: false })
export const translationRetry = ref(0)

const cache = new Map()
const pending = new Map()
const inFlight = new Map()
let worker
let nextId = 0

class TranslationCancelled extends Error {}

function stopWorker() {
  worker?.terminate()
  worker = undefined
  for (const request of pending.values()) request.reject(new TranslationCancelled())
  pending.clear()
  inFlight.clear()
  translationState.pending = 0
}

function getWorker() {
  if (worker) return worker
  const instance = new Worker(new URL('./translation.worker.js', import.meta.url), { type: 'module' })
  instance.onmessage = ({ data }) => {
    const request = pending.get(data.id)
    if (!request) return
    pending.delete(data.id)
    translationState.pending = pending.size
    if (data.error) {
      translationState.failed = true
      request.reject(new Error(data.error))
    } else {
      cache.set(request.key, data.text)
      request.resolve(data.text)
    }
  }
  instance.onerror = () => {
    translationState.failed = true
    const error = new Error('Local translation worker failed')
    for (const request of pending.values()) request.reject(error)
    pending.clear()
    inFlight.clear()
    translationState.pending = 0
    instance.terminate()
    if (worker === instance) worker = undefined
  }
  worker = instance
  return instance
}

export function setLanguage(value) {
  if (value === language.value) return
  stopWorker()
  translationState.failed = false
  language.value = value
}

export function retryTranslations() {
  stopWorker()
  translationState.failed = false
  translationRetry.value++
}

export function translateText(value, target) {
  const text = value == null ? '' : String(value)
  const hasChinese = /[\u3400-\u9fff]/u.test(text)
  if (!text.trim() || (target === 'en' && !hasChinese)
      || (target === 'zh' && (hasChinese || !/[a-zA-Z]{2}/.test(text)))) {
    return Promise.resolve(text)
  }
  const key = `${target}:${text}`
  if (cache.has(key)) return Promise.resolve(cache.get(key))
  if (inFlight.has(key)) return inFlight.get(key)
  const id = ++nextId
  const promise = new Promise((resolve, reject) => {
    pending.set(id, { key, resolve, reject })
    translationState.pending = pending.size
    try {
      getWorker().postMessage({ id, text, target })
    } catch (error) {
      pending.delete(id)
      translationState.pending = pending.size
      translationState.failed = true
      reject(error)
    }
  })
  inFlight.set(key, promise)
  const clear = () => {
    if (inFlight.get(key) === promise) inFlight.delete(key)
  }
  promise.then(clear, clear)
  return promise
}

export function isTranslationCancelled(error) {
  return error instanceof TranslationCancelled
}
