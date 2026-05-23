<template>
  <div class="placeholder-card">
    <header>
      <h2>{{ title }}</h2>
      <p>{{ description }}</p>
    </header>
    <section class="quick-fields">
      <div class="field" v-for="item in fields" :key="item.label">
        <span class="label">{{ item.label }}</span>
        <span class="value">{{ item.value }}</span>
      </div>
    </section>
  </div>
</template>

<script setup>
import { defineProps } from 'vue'

defineProps({
  title: {
    type: String,
    required: true
  },
  description: {
    type: String,
    default: ''
  },
  fields: {
    type: Array,
    default: () => []
  }
})
</script>

<style scoped>
.placeholder-card {
  background: #ffffff;
  border: 1px solid #e6ebf2;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 6px 18px rgba(20, 43, 74, 0.06);
}

header h2 {
  margin: 0;
  font-size: 18px;
  color: #1d2b3a;
}

header p {
  margin: 8px 0 18px;
  color: #5e6b7a;
  font-size: 13px;
}

.quick-fields {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 12px;
}

.field {
  background: #f7f9fc;
  border-radius: 8px;
  padding: 10px 12px;
}

.label {
  display: block;
  font-size: 12px;
  color: #7a8796;
}

.value {
  display: block;
  margin-top: 6px;
  color: #1f2d3d;
  font-weight: 600;
}
</style>
