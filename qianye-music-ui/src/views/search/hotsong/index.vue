<template>
  <ContentWrap>
    <el-form ref="queryFormRef" :model="queryParams" inline @submit.prevent>
      <el-form-item label="歌名" prop="name">
        <el-input
          v-model="queryParams.name"
          placeholder="输入歌名"
          clearable
          class="!w-180px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item
        v-for="filter in statusFilters"
        :key="filter.field"
        :label="filter.label"
        :prop="filter.field"
      >
        <el-select
          v-model="queryParams[filter.field]"
          placeholder="全部"
          clearable
          class="!w-100px"
        >
          <el-option
            v-for="option in getIntDictOptions(filter.dictType)"
            :key="option.value"
            :label="option.label"
            :value="option.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button @click="handleQuery"><Icon icon="ep:search" class="mr-5px" /> 搜索</el-button>
        <el-button @click="resetQuery"><Icon icon="ep:refresh" class="mr-5px" /> 重置</el-button>
        <el-button
          type="primary"
          plain
          @click="openForm('create')"
          v-hasPermi="['search:hot-song:create']"
        >
          <Icon icon="ep:plus" class="mr-5px" /> 新增
        </el-button>
      </el-form-item>
    </el-form>
  </ContentWrap>

  <ContentWrap>
    <el-table v-loading="loading" :data="list" row-key="id" stripe show-overflow-tooltip>
      <el-table-column label="歌名" prop="name" />
      <el-table-column label="歌手" prop="singerName" />
      <el-table-column label="专辑" prop="albumName" />
      <el-table-column label="歌曲 ID" prop="orgId" />
      <el-table-column label="热度" prop="hot" align="right" />
      <el-table-column label="版权" prop="isCopyright" align="center">
        <template #default="{ row }">
          <dict-tag :type="DICT_TYPE.SEARCH_SONG_COPYRIGHT" :value="row.isCopyright" />
        </template>
      </el-table-column>
      <el-table-column label="到期日" prop="invalidate" align="center">
        <template #default="{ row }">{{ row.invalidate || '—' }}</template>
      </el-table-column>
      <el-table-column label="上下架" prop="isEnabled" align="center">
        <template #default="{ row }">
          <dict-tag :type="DICT_TYPE.SEARCH_SONG_ENABLED" :value="row.isEnabled" />
        </template>
      </el-table-column>
      <el-table-column label="发布" prop="firstStartState" align="center">
        <template #default="{ row }">
          <dict-tag :type="DICT_TYPE.SEARCH_SONG_PUBLISH_STATE" :value="row.firstStartState" />
        </template>
      </el-table-column>
      <el-table-column label="操作" min-width="155" align="center">
        <template #default="{ row }">
          <el-button
            link
            type="primary"
            @click="openForm('update', row.id)"
            v-hasPermi="['search:hot-song:update']"
          >
            编辑
          </el-button>
          <el-button
            link
            type="primary"
            :loading="updatingIds.has(row.id)"
            @click="handleUpdateEnabled(row)"
            v-hasPermi="['search:hot-song:update']"
          >
            {{ row.isEnabled === 1 ? '下架' : '上架' }}
          </el-button>
          <el-button
            link
            type="danger"
            @click="handleDelete(row.id)"
            v-hasPermi="['search:hot-song:delete']"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <Pagination
      v-model:page="queryParams.pageNo"
      v-model:limit="queryParams.pageSize"
      :total="total"
      @pagination="getList"
    />
  </ContentWrap>

  <HotSongForm ref="formRef" @success="getList" />
</template>

<script setup lang="ts">
import { HotSongApi, type HotSong, type HotSongPageParams } from '@/api/search/hotsong'
import { DICT_TYPE, getIntDictOptions } from '@/utils/dict'
import type { FormInstance } from 'element-plus'
import HotSongForm from './HotSongForm.vue'

defineOptions({ name: 'HotSong' })

const message = useMessage()
const { t } = useI18n()

const statusFilters = [
  { label: '版权', field: 'isCopyright', dictType: DICT_TYPE.SEARCH_SONG_COPYRIGHT },
  { label: '上下架', field: 'isEnabled', dictType: DICT_TYPE.SEARCH_SONG_ENABLED },
  { label: '发布', field: 'firstStartState', dictType: DICT_TYPE.SEARCH_SONG_PUBLISH_STATE }
] as const

const loading = ref(true)
const list = ref<HotSong[]>([])
const total = ref(0)
const queryParams = reactive<HotSongPageParams>({ pageNo: 1, pageSize: 10 })
const queryFormRef = ref<FormInstance>()
const formRef = ref<InstanceType<typeof HotSongForm>>()
const updatingIds = reactive(new Set<number>())

const getList = async () => {
  loading.value = true
  try {
    const data = await HotSongApi.getHotSongPage(queryParams)
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const handleQuery = () => {
  queryParams.pageNo = 1
  return getList()
}

const resetQuery = () => {
  queryFormRef.value?.resetFields()
  return handleQuery()
}

const openForm = (type: 'create' | 'update', id?: number) => {
  return formRef.value?.open(type, id)
}

const handleUpdateEnabled = async (song: HotSong) => {
  const isEnabled = song.isEnabled === 1 ? 0 : 1
  updatingIds.add(song.id)
  try {
    await HotSongApi.updateHotSongEnabled(song.id, isEnabled)
    message.success(isEnabled === 1 ? '已上架' : '已下架')
    await getList()
  } finally {
    updatingIds.delete(song.id)
  }
}

const handleDelete = async (id: number) => {
  try {
    await message.delConfirm()
    await HotSongApi.deleteHotSong(id)
    message.success(t('common.delSuccess'))
    await getList()
  } catch {}
}

onMounted(getList)
</script>
