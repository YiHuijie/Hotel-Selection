<script setup>
defineProps({
  evaluation: { type: Object, required: true },
  t: { type: Function, required: true },
})

function percentage(value, total) {
  if (value == null || total == null || total === 0) return '—'
  return `${(value * 100 / total).toFixed(1)}%（${value}/${total}）`
}
</script>

<template>
  <section class="evaluation" :aria-label="t('evaluation')">
    <p class="eyebrow">{{ t('sessionEvaluation') }}</p>
    <div class="evaluation-grid">
      <div><span>{{ t('modelCalls') }}</span><strong>{{ evaluation.modelCalls == null ? '—' : `${evaluation.modelCalls} ${t('times')}` }}</strong></div>
      <div><span>{{ t('hardRate') }}</span><strong>{{ percentage(evaluation.hardSatisfied, evaluation.hardTotal) }}</strong></div>
      <div><span>{{ t('preferenceRate') }}</span><strong>{{ percentage(evaluation.preferenceSatisfied, evaluation.preferenceTotal) }}</strong></div>
      <div><span>{{ t('errorRate') }}</span><strong>{{ percentage(evaluation.errorCount, evaluation.requestCount) }}</strong></div>
    </div>
    <p class="evaluation-note">
      {{ t('evaluationNote') }}
      <span v-if="evaluation.preferenceUnknown != null">（{{ t('unknownCount') }} {{ evaluation.preferenceUnknown }} {{ t('items') }}）</span>
      {{ t('errorRateNote') }}
    </p>
    <p v-if="!evaluation.historyComplete" class="evaluation-note">
      {{ t('incompleteEvaluation') }}
    </p>
  </section>
</template>
