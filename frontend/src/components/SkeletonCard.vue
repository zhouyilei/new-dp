<template>
  <div class="sk-card">
    <div class="skeleton sk-img"></div>
    <div class="sk-body">
      <div class="skeleton sk-line-xs"></div>
      <div class="skeleton sk-line-lg"></div>
      <div class="skeleton sk-line-md"></div>
      <div class="sk-foot">
        <div class="skeleton sk-pill"></div>
        <div class="skeleton sk-pill-sm"></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.sk-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-lg);
  overflow: hidden;
}
.sk-img {
  width: 100%;
  aspect-ratio: 4 / 3;
  border-radius: 0;
}
.sk-body {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.sk-line-xs {
  width: 34%;
  height: 12px;
}
.sk-line-lg {
  width: 78%;
  height: 18px;
}
.sk-line-md {
  width: 92%;
  height: 13px;
}
.sk-foot {
  margin-top: 6px;
  padding-top: 12px;
  border-top: 1px solid var(--border-light);
  display: flex;
  justify-content: space-between;
}
.sk-pill {
  width: 70px;
  height: 18px;
}
.sk-pill-sm {
  width: 52px;
  height: 14px;
}
</style>
