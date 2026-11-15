<template>
  <div class="stat-card" :style="{ '--accent': color }">
    <div class="glow"></div>
    <div class="stat-icon">{{ icon }}</div>
    <div class="stat-body">
      <div class="stat-value">
        <span class="num">{{ display }}</span>
        <span v-if="suffix" class="suffix">{{ suffix }}</span>
      </div>
      <div class="stat-label">{{ label }}</div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'

const props = defineProps({
  label: { type: String, default: '' },
  value: { type: Number, default: 0 },
  suffix: { type: String, default: '' },
  icon: { type: String, default: '' },
  color: { type: String, default: '#00d4ff' },
  decimals: { type: Number, default: 0 }
})

const display = ref('0')
let raf = null

function animate(to) {
  const from = Number(display.value) || 0
  const start = performance.now()
  const duration = 800
  cancelAnimationFrame(raf)
  function step(t) {
    const p = Math.min(1, (t - start) / duration)
    const eased = 1 - Math.pow(1 - p, 3)
    const v = from + (to - from) * eased
    display.value = props.decimals > 0 ? v.toFixed(props.decimals) : Math.round(v).toString()
    if (p < 1) raf = requestAnimationFrame(step)
  }
  raf = requestAnimationFrame(step)
}

watch(
  () => props.value,
  (v) => animate(Number(v) || 0),
  { immediate: true }
)
</script>

<style scoped>
.stat-card {
  position: relative;
  display: flex;
  align-items: center;
  height: 100%;
  padding: 0 26px;
  background: linear-gradient(135deg, rgba(10, 42, 78, 0.85), rgba(8, 26, 50, 0.85));
  border: 1px solid rgba(0, 212, 255, 0.22);
  border-radius: 10px;
  overflow: hidden;
}

.stat-card::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 3px;
  background: var(--accent);
  box-shadow: 0 0 14px var(--accent);
}

.glow {
  position: absolute;
  right: -40px;
  top: -40px;
  width: 160px;
  height: 160px;
  background: radial-gradient(circle, var(--accent) 0%, transparent 70%);
  opacity: 0.18;
}

.stat-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  margin-right: 18px;
  font-size: 26px;
  border-radius: 12px;
  background: rgba(0, 212, 255, 0.1);
  border: 1px solid rgba(0, 212, 255, 0.2);
}

.stat-body {
  min-width: 0;
}

.stat-value {
  display: flex;
  align-items: baseline;
  font-family: 'DIN Alternate', 'Bahnschrift', 'Consolas', monospace;
  color: var(--accent);
  text-shadow: 0 0 16px rgba(0, 212, 255, 0.45);
}

.num {
  font-size: 34px;
  font-weight: 700;
  letter-spacing: 1px;
}

.suffix {
  margin-left: 4px;
  font-size: 16px;
}

.stat-label {
  margin-top: 4px;
  font-size: 13px;
  color: #8fb6da;
  letter-spacing: 1px;
}
</style>
