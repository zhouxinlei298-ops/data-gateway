<template>
  <router-view v-slot="{ Component, route }">
    <transition mode="out-in" name="fade-transform" appear>
      <component :is="Component" :key="route.fullPath" />
    </transition>
  </router-view>
</template>

<script lang="ts" setup></script>
