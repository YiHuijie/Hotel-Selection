<script setup>
import { ref, watch } from 'vue'
import { isTranslationCancelled, language, translateText, translationRetry } from './translation'

const props = defineProps({ text: { type: [String, Number], default: '' } })
const displayed = ref('')
let version = 0

watch([() => props.text, language, translationRetry], async ([text, target]) => {
  const current = ++version
  displayed.value = text == null ? '' : String(text)
  try {
    const translated = await translateText(text, target)
    if (current === version) displayed.value = translated
  } catch (error) {
    if (!isTranslationCancelled(error)) console.error('Local translation failed', error)
  }
}, { immediate: true })
</script>

<template>
  <span :title="displayed !== String(text ?? '') ? String(text) : undefined">{{ displayed }}</span>
</template>
