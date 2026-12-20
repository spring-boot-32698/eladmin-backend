<template>
  <div class="app-container">
    <el-alert :closable="false" :title="$t('nested.menu1.menu11.level3Menu1')" type="success" />
    <el-form label-width="170px" style="margin-top: 20px">
      <el-form-item :label="$t('nested.menu1.menu11.level3MenuCacheTest')">
        <el-input v-model="input" :placeholder="$t('nested.menu1.menu11.enterContent')" style="width: 360px;" />
      </el-form-item>
    </el-form>
    <div>
      <blockquote class="my-blockquote"> {{ $t('nested.menu1.menu11.level3MenuCacheSetup') }}</blockquote>
      <pre class="my-code">
 {{ $t('nested.menu1.menu11.n1UpdateFrontendBackendCode') }} <a href="https://gitee.com/elunez/eladmin/commit/43d1a63577f9d5347924355708429a2d210e29f7" target="_blank">{{ $t('nested.menu1.menu11.commit1') }}</a>、<a href="https://gitee.com/elunez/eladmin/commit/46393875148fcca5eaa327d4073f72edb3752f5c" target="_blank">{{ $t('nested.menu1.menu11.commit2') }}</a>、<a href="https://gitee.com/elunez/eladmin-web/commit/c93c99d8921abbb2c52afc806635f5ca08d6bda8" target="_blank">{{ $t('nested.menu1.menu11.commit3') }}</a>
 {{ $t('nested.menu1.menu11.n2SetMenuTypeLevel') }}
 </pre>
      <blockquote class="my-blockquote">{{ $t('nested.menu1.menu11.moreHelp') }}</blockquote>
      <pre class="my-code">{{ $t('nested.menu1.menu11.qqGroupsGroup1891137268') }}</pre>
    </div>
  </div>
</template>
<script>
export default {
  name: 'Test',
  data() {
    return {
      input: ''
    }
  }
}
</script>
<style scoped>
  .my-code a{
    color:#009688;
  }
</style>
