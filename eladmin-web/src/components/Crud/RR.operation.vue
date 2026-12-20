<!--搜索与重置-->
<template>
  <span class="rr-opts">
    <el-button class="filter-item" size="small" type="primary" icon="Search" @click="crud.toQuery">{{ $t('common.search') }}</el-button>
    <el-button v-if="crud.optShow.reset" class="filter-item" size="small" icon="Refresh" @click="crud.resetQuery()">{{ $t('common.reset') }}</el-button>
  </span>
</template>
<script>
import { crud } from '@crud/crud'
export default {
  mixins: [crud()],
  props: {
    itemClass: {
      type: String,
      required: false,
      default: ''
    }
  }
}
</script>
