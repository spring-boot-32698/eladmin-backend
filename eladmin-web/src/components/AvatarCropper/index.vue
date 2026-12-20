<template>
  <el-dialog
    :model-value="modelValue"
    :title="$t('components.avatarCropper.changeAvatar')"
    width="640px"
    append-to-body
    :close-on-click-modal="false"
    @update:model-value="handleClose"
    @closed="resetCropper"
  >
    <div class="avatar-cropper-body">
      <div class="cropper-stage">
        <div v-if="!imageSrc" class="cropper-placeholder" @click="triggerFileSelect">
          <el-icon class="placeholder-icon"><UploadFilled /></el-icon>
          <div class="placeholder-title">{{ $t('components.avatarCropper.clickChooseLocalAvatarImage') }}</div>
          <div class="placeholder-tip">{{ $t('components.avatarCropper.supportsJpgPngGifWebP') }}</div>
        </div>
        <div v-else class="cropper-canvas-wrap">
          <img ref="cropImage" :src="imageSrc" :alt="$t('components.avatarCropper.cropPreview')">
        </div>
      </div>

      <div class="cropper-side">
        <div class="preview-title">{{ $t('components.avatarCropper.resultPreview') }}</div>
        <div class="preview-box preview-circle">
          <img v-if="previewUrl" :src="previewUrl" :alt="$t('components.avatarCropper.roundAvatarPreview')">
          <div v-else class="preview-empty">{{ $t('components.avatarCropper.noPreview') }}</div>
        </div>
        <div class="preview-hint">{{ $t('components.avatarCropper.n100100RoundAvatar') }}</div>

        <div class="cropper-tools">
          <el-button size="small" icon="FolderOpened" @click="triggerFileSelect">{{ $t('components.avatarCropper.chooseImage') }}</el-button>
          <div class="tool-row">
            <el-button size="small" :disabled="!imageSrc" icon="ZoomIn" :title="$t('components.avatarCropper.zoom')" @click="zoom(0.15)" />
            <el-button size="small" :disabled="!imageSrc" icon="ZoomOut" :title="$t('components.avatarCropper.zoomOut')" @click="zoom(-0.15)" />
            <el-button size="small" :disabled="!imageSrc" icon="RefreshLeft" :title="$t('components.avatarCropper.rotateLeft')" @click="rotate(-90)" />
            <el-button size="small" :disabled="!imageSrc" icon="RefreshRight" :title="$t('components.avatarCropper.rotateRight')" @click="rotate(90)" />
          </div>
        </div>
      </div>
    </div>

    <input
      ref="fileInput"
      type="file"
      accept="image/png,image/jpeg,image/gif,image/webp"
      class="hidden-file-input"
      @change="onFileChange"
    >

    <template #footer>
      <div class="dialog-footer">
        <el-button size="small" @click="handleClose(false)">{{ $t('common.cancel') }}</el-button>
        <el-button
          type="primary"
          size="small"
          :disabled="!imageSrc"
          :loading="uploading"
          @click="handleUpload"
        >
          {{ $t('components.avatarCropper.saveAvatar') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script>
import { markRaw } from 'vue'
import axios from 'axios'
import Cropper from 'cropperjs'
import 'cropperjs/dist/cropper.css'

import { t as $t } from '@/i18n'
/**
 * 头像裁剪上传弹窗（基于 cropperjs + Element Plus，替代无 Vue 3 版的 vue-image-crop-upload）
 */
export default {
  name: 'AvatarCropper',
  props: {
    modelValue: {
      type: Boolean,
      default: false
    },
    url: {
      type: String,
      required: true
    },
    headers: {
      type: Object,
      default: () => ({})
    },
    field: {
      type: String,
      default: 'avatar'
    }
  },
  emits: ['update:modelValue', 'crop-upload-success', 'crop-upload-fail'],
  data() {
    return {
      imageSrc: '',
      previewUrl: '',
      fileName: 'avatar.png',
      uploading: false,
      cropper: null
    }
  },
  beforeUnmount() {
    this.destroyCropper()
  },
  methods: {
    handleClose(val) {
      this.$emit('update:modelValue', val)
    },
    triggerFileSelect() {
      if (this.$refs.fileInput) {
        this.$refs.fileInput.value = ''
        this.$refs.fileInput.click()
      }
    },
    onFileChange(e) {
      const file = e.target && e.target.files && e.target.files[0]
      if (!file) return
      if (!file.type || !file.type.startsWith('image/')) {
        this.$message.warning($t('components.avatarCropper.chooseImageFile'))
        return
      }
      this.fileName = file.name || 'avatar.png'
      const reader = new FileReader()
      reader.onload = evt => {
        this.imageSrc = evt.target.result
        this.$nextTick(() => {
          this.initCropper()
        })
      }
      reader.readAsDataURL(file)
    },
    initCropper() {
      this.destroyCropper()
      const img = this.$refs.cropImage
      if (!img) return
      this.cropper = markRaw(new Cropper(img, {
        aspectRatio: 1,
        viewMode: 1,
        dragMode: 'move',
        autoCropArea: 0.85,
        background: true,
        guides: true,
        crop: () => {
          this.updatePreview()
        }
      }))
    },
    updatePreview() {
      if (!this.cropper) return
      const canvas = this.cropper.getCroppedCanvas({
        width: 160,
        height: 160,
        imageSmoothingQuality: 'high'
      })
      if (canvas) {
        this.previewUrl = canvas.toDataURL('image/png')
      }
    },
    zoom(ratio) {
      if (this.cropper) {
        this.cropper.zoom(ratio)
      }
    },
    rotate(deg) {
      if (this.cropper) {
        this.cropper.rotate(deg)
      }
    },
    destroyCropper() {
      if (this.cropper) {
        this.cropper.destroy()
        this.cropper = null
      }
    },
    resetCropper() {
      this.destroyCropper()
      this.imageSrc = ''
      this.previewUrl = ''
      this.uploading = false
    },
    handleUpload() {
      if (!this.cropper) return
      const canvas = this.cropper.getCroppedCanvas({
        width: 300,
        height: 300,
        imageSmoothingQuality: 'high'
      })
      if (!canvas) {
        this.$message.error($t('components.avatarCropper.failedGenerateCroppedAvatar'))
        return
      }
      this.uploading = true
      canvas.toBlob(blob => {
        if (!blob) {
          this.uploading = false
          this.$message.error($t('components.avatarCropper.failedGenerateAvatarFile'))
          return
        }
        const formData = new FormData()
        formData.append(this.field, blob, this.fileName.replace(/\.[^.]+$/, '') + '.png')
        axios.post(this.url, formData, {
          headers: this.headers
        }).then(res => {
          this.uploading = false
          this.$message.success($t('components.avatarCropper.avatarUpdatedSuccessfully'))
          this.$emit('crop-upload-success', res.data)
          this.handleClose(false)
        }).catch(err => {
          this.uploading = false
          const msg = (err && err.response && err.response.data && err.response.data.message) || $t('components.avatarCropper.failedUploadAvatar')
          this.$message.error(msg)
          this.$emit('crop-upload-fail', err)
        })
      }, 'image/png')
    }
  }
}
</script>

<style lang="scss" scoped>
.avatar-cropper-body {
  display: flex;
  gap: 20px;
  align-items: stretch;
}

.cropper-stage {
  flex: 1;
  min-width: 0;
  height: 300px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #e5e7eb;
  background: #f8fafc;
}

.cropper-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  cursor: pointer;
  color: #64748b;
  transition: background-color 0.2s ease, color 0.2s ease;

  &:hover {
    background: #f1f5f9;
    color: var(--theme-color, #1677ff);
  }

  .placeholder-icon {
    font-size: 38px;
  }

  .placeholder-title {
    font-size: 14px;
    font-weight: 500;
  }

  .placeholder-tip {
    font-size: 12px;
    color: #94a3b8;
  }
}

.cropper-canvas-wrap {
  width: 100%;
  height: 100%;

  img {
    display: block;
    max-width: 100%;
  }
}

.cropper-side {
  width: 176px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.preview-title {
  font-size: 13px;
  font-weight: 500;
  color: #374151;
  margin-bottom: 12px;
}

.preview-box {
  width: 108px;
  height: 108px;
  border: 1px solid #e5e7eb;
  background: #f8fafc;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;

  &.preview-circle {
    border-radius: 50%;
  }

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
}

.preview-empty {
  font-size: 12px;
  color: #9ca3af;
}

.preview-hint {
  margin-top: 8px;
  font-size: 12px;
  color: #94a3b8;
}

.cropper-tools {
  margin-top: auto;
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;

  > .el-button {
    width: 100%;
  }

  .tool-row {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 6px;

    .el-button {
      margin: 0;
      padding: 0;
    }
  }
}

.hidden-file-input {
  display: none;
}

@media (max-width: 640px) {
  .avatar-cropper-body {
    flex-direction: column;
  }

  .cropper-side {
    width: 100%;
  }
}
</style>
