<template>
  <view :id="chartId" class="lf-chart"></view>
</template>

<script>
import * as echarts from 'echarts'

let seed = 0

export default {
  name: 'lf-chart',
  props: {
    option: {
      type: Object,
      default: () => ({})
    }
  },
  data() {
    seed += 1
    return {
      chartId: 'lf-chart-' + seed + '-' + Math.floor(Math.random() * 100000),
      chart: null
    }
  },
  watch: {
    option: {
      deep: true,
      handler(val) {
        if (this.chart && val) {
          this.chart.setOption(val, true)
        }
      }
    }
  },
  mounted() {
    this.initChart()
    // #ifdef H5
    window.addEventListener('resize', this.resize)
    // #endif
  },
  beforeUnmount() {
    // #ifdef H5
    window.removeEventListener('resize', this.resize)
    // #endif
    if (this.chart) {
      this.chart.dispose()
      this.chart = null
    }
  },
  methods: {
    initChart() {
      // #ifdef H5
      this.$nextTick(() => {
        const el = document.getElementById(this.chartId)
        if (!el) return
        this.chart = echarts.init(el)
        this.chart.setOption(this.option || {}, true)
      })
      // #endif
    },
    resize() {
      if (this.chart) this.chart.resize()
    }
  }
}
</script>

<style scoped>
.lf-chart {
  width: 100%;
  height: 100%;
}
</style>
