<template>
  <Dialog :title="dialogTitle" v-model="dialogVisible">
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="76px"
      v-loading="formLoading"
      @submit.prevent
    >
      <el-form-item label="歌曲 ID" prop="orgId">
        <el-input v-model.trim="formData.orgId" :disabled="formType === 'update'" maxlength="40" />
      </el-form-item>
      <el-form-item label="歌名" prop="name">
        <el-input v-model.trim="formData.name" maxlength="255" />
      </el-form-item>
      <el-form-item label="歌手" prop="singerName">
        <el-input v-model.trim="formData.singerName" maxlength="255" />
      </el-form-item>
      <el-form-item label="专辑" prop="albumName">
        <el-input v-model="formData.albumName" maxlength="255" clearable />
      </el-form-item>
      <el-form-item label="热度" prop="hot">
        <el-input-number v-model="formData.hot" :min="0" :precision="0" controls-position="right" />
      </el-form-item>
      <el-form-item label="版权" prop="isCopyright">
        <el-select v-model="formData.isCopyright" placeholder="选择版权" class="!w-full">
          <el-option
            v-for="option in getIntDictOptions(DICT_TYPE.SEARCH_SONG_COPYRIGHT)"
            :key="option.value"
            :label="option.label"
            :value="option.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="到期日" prop="invalidate">
        <el-date-picker
          v-model="formData.invalidate"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="选择日期"
        />
      </el-form-item>
      <el-form-item label="发行日期" prop="releaseDate">
        <el-date-picker
          v-model="formData.releaseDate"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="选择日期"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button type="primary" :loading="formLoading" @click="submitForm">确定</el-button>
      <el-button @click="dialogVisible = false">取消</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import { HotSongApi, type HotSongFields } from '@/api/search/hotsong'
import { DICT_TYPE, getIntDictOptions } from '@/utils/dict'
import type { FormInstance, FormRules } from 'element-plus'

defineOptions({ name: 'HotSongForm' })

type FormData = Omit<HotSongFields, 'hot' | 'isCopyright'> & {
  id?: number
  orgId: string
  hot?: number
  isCopyright?: number
}

const { t } = useI18n()
const message = useMessage()
const emit = defineEmits(['success'])
const formRef = ref<FormInstance>()
const dialogVisible = ref(false)
const formType = ref<'create' | 'update'>('create')
const dialogTitle = computed(() => t('action.' + formType.value))
const formLoading = ref(false)
const emptyForm = (): FormData => ({
  orgId: '',
  name: '',
  singerName: '',
  albumName: null,
  hot: 0,
  invalidate: null,
  releaseDate: null
})
const formData = ref<FormData>(emptyForm())
const formRules: FormRules<FormData> = {
  orgId: [{ required: true, message: '请输入歌曲 ID', trigger: 'blur' }],
  name: [{ required: true, message: '请输入歌名', trigger: 'blur' }],
  singerName: [{ required: true, message: '请输入歌手', trigger: 'blur' }],
  hot: [{ required: true, message: '请输入热度', trigger: 'change' }],
  isCopyright: [{ required: true, message: '请选择版权', trigger: 'change' }]
}

const open = async (type: 'create' | 'update', id?: number) => {
  formType.value = type
  formData.value = emptyForm()
  formRef.value?.clearValidate()
  dialogVisible.value = true
  if (id !== undefined) {
    formLoading.value = true
    try {
      formData.value = await HotSongApi.getHotSong(id)
    } catch (error) {
      dialogVisible.value = false
      throw error
    } finally {
      formLoading.value = false
    }
  }
}
defineExpose({ open })

const submitForm = async () => {
  if (!formRef.value || !(await formRef.value.validate())) {
    return
  }
  const { id, orgId, name, singerName, albumName, hot, isCopyright, invalidate, releaseDate } =
    formData.value
  if (hot == null || isCopyright == null) {
    return
  }

  const data: HotSongFields = {
    name,
    singerName,
    albumName: albumName || null,
    hot,
    isCopyright,
    invalidate: invalidate || null,
    releaseDate: releaseDate || null
  }

  formLoading.value = true
  try {
    if (id === undefined) {
      await HotSongApi.createHotSong({ ...data, orgId })
      message.success(t('common.createSuccess'))
    } else {
      await HotSongApi.updateHotSong({ ...data, id })
      message.success(t('common.updateSuccess'))
    }
    dialogVisible.value = false
    emit('success')
  } finally {
    formLoading.value = false
  }
}
</script>
