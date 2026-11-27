import { env, pipeline } from '@huggingface/transformers'

env.remoteHost = 'https://hf-mirror.com/'
env.allowLocalModels = false
// The mirror does not consistently allow cross-origin Range requests for metadata.
env.fetch = (input, options) => {
  const headers = new Headers(options?.headers)
  if (typeof input === 'string' && input.startsWith(env.remoteHost)
      && options?.method === 'GET' && headers.get('Range') === 'bytes=0-0') {
    headers.delete('Range')
    return fetch(input, { ...options, method: 'HEAD', headers, cache: 'default' })
  }
  return fetch(input, options)
}

const models = {
  en: 'Xenova/opus-mt-zh-en',
  zh: 'Xenova/opus-mt-en-zh',
}
const translators = new Map()
let queue = Promise.resolve()

function chunks(text) {
  const segments = text.match(/[^。！？!?；;\n]+[。！？!?；;\n]*|[。！？!?；;\n]+/gu) || [text]
  return segments.flatMap(segment => {
    const parts = []
    let remaining = Array.from(segment)
    while (remaining.length > 180) {
      let end = 180
      const lastSpace = remaining.slice(0, end).lastIndexOf(' ')
      if (lastSpace > 80) end = lastSpace + 1
      parts.push(remaining.slice(0, end).join(''))
      remaining = remaining.slice(end)
    }
    if (remaining.length) parts.push(remaining.join(''))
    return parts
  })
}

async function translate(text, target) {
  if (!translators.has(target)) {
    translators.set(target, pipeline('translation', models[target], { dtype: 'q8' }))
  }
  const translator = await translators.get(target)
  const result = []
  for (const chunk of chunks(text)) {
    const output = await translator(chunk, { max_new_tokens: 384 })
    if (!output[0]?.translation_text) throw new Error('Empty translation')
    result.push(output[0].translation_text.trim())
  }
  return result.join(target === 'en' ? ' ' : '')
}

self.onmessage = ({ data }) => {
  queue = queue.then(async () => {
    try {
      const text = await translate(data.text, data.target)
      self.postMessage({ id: data.id, text })
    } catch (error) {
      console.error('Local translation model failed', error)
      self.postMessage({ id: data.id, error: 'Local translation failed' })
    }
  })
}
