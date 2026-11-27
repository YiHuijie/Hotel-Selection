import assert from 'node:assert/strict'
import { test } from 'node:test'
import {
  isTranslationCancelled,
  language,
  retryTranslations,
  setLanguage,
  translateText,
  translationState,
} from './translation.js'

class FakeWorker {
  static instances = []
  messages = []
  terminated = false

  constructor() {
    FakeWorker.instances.push(this)
  }

  postMessage(message) {
    this.messages.push(message)
  }

  terminate() {
    this.terminated = true
  }

  respond(text) {
    this.onmessage({ data: { id: this.messages[0].id, text } })
  }
}

globalThis.Worker = FakeWorker

test('switching languages cancels old work without removing a new matching request', async () => {
  setLanguage('en')
  const first = translateText('测试内容', 'en')
  const firstResult = first.catch(error => error)
  const oldWorker = FakeWorker.instances.at(-1)
  setLanguage('zh')
  setLanguage('en')
  const current = translateText('测试内容', 'en')
  assert.ok(isTranslationCancelled(await firstResult))
  assert.equal(oldWorker.terminated, true)
  assert.equal(translateText('测试内容', 'en'), current)
  assert.equal(translationState.pending, 1)
  FakeWorker.instances.at(-1).respond('test content')
  assert.equal(await current, 'test content')
  assert.equal(translationState.pending, 0)
  assert.equal(await translateText('测试内容', 'en'), 'test content')
})

test('worker failures are visible and retry permits a new request', async () => {
  const result = translateText('另一段文字', 'en').catch(error => error)
  FakeWorker.instances.at(-1).onerror()
  assert.match((await result).message, /worker failed/)
  assert.equal(translationState.failed, true)
  retryTranslations()
  assert.equal(translationState.failed, false)
  const retry = translateText('另一段文字', 'en')
  FakeWorker.instances.at(-1).respond('another passage')
  assert.equal(await retry, 'another passage')
  setLanguage('zh')
  assert.equal(language.value, 'zh')
})
