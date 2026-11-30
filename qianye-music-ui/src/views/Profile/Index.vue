<script lang="ts" setup>
import { computed, onMounted, reactive, ref } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ContentWrap } from '@/components/ContentWrap'
import {
  getUserProfile,
  updateUserPassword,
  updateUserProfile,
  type ProfileVO
} from '@/api/system/user/profile'
import { getSessionEpoch, isCurrentSession, useUserStore } from '@/store/modules/user'

defineOptions({ name: 'Profile' })

const { t } = useI18n()
const message = useMessage()
const userStore = useUserStore()
const profile = ref<ProfileVO>()
const loading = ref(true)
const savingProfile = ref(false)
const savingPassword = ref(false)
const profileFormRef = ref<FormInstance>()
const passwordFormRef = ref<FormInstance>()

const profileForm = reactive({ nickname: '', email: '' })
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const profileRules = computed<FormRules>(() => ({
  nickname: [
    { required: true, whitespace: true, message: t('profile.rules.nickname'), trigger: 'blur' }
  ],
  email: [{ type: 'email', message: t('profile.rules.truemail'), trigger: 'blur' }]
}))

const passwordRules = computed<FormRules>(() => ({
  oldPassword: [
    { required: true, message: t('profile.password.oldPwdMsg'), trigger: 'blur' },
    { min: 4, max: 16, message: t('profile.password.pwdRules'), trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: t('profile.password.newPwdMsg'), trigger: 'blur' },
    { min: 4, max: 16, message: t('profile.password.pwdRules'), trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: t('profile.password.cfPwdMsg'), trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        callback(
          value === passwordForm.newPassword ? undefined : new Error(t('profile.password.diffPwd'))
        )
      },
      trigger: 'blur'
    }
  ]
}))

const loadProfile = async () => {
  loading.value = true
  try {
    const data: ProfileVO = await getUserProfile()
    profile.value = data
    profileForm.nickname = data.nickname ?? ''
    profileForm.email = data.email ?? ''
  } catch {
    profile.value = undefined
  } finally {
    loading.value = false
  }
}

const saveProfile = async () => {
  const form = profileFormRef.value
  if (!form || savingProfile.value) return
  const epoch = getSessionEpoch()
  savingProfile.value = true
  try {
    if (!(await form.validate().catch(() => false))) return
    const nickname = profileForm.nickname.trim()
    const email = profileForm.email.trim()
    await updateUserProfile({ nickname, email })
    if (!isCurrentSession(epoch)) return
    profileForm.nickname = nickname
    profileForm.email = email
    await userStore.setUserNicknameAction(nickname)
    message.success(t('common.updateSuccess'))
  } finally {
    savingProfile.value = false
  }
}

const savePassword = async () => {
  const form = passwordFormRef.value
  if (!form || savingPassword.value) return
  savingPassword.value = true
  try {
    if (!(await form.validate().catch(() => false))) return
    await updateUserPassword(passwordForm.oldPassword, passwordForm.newPassword)
    form.resetFields()
    message.success(t('common.updateSuccess'))
  } finally {
    savingPassword.value = false
  }
}

onMounted(loadProfile)
</script>

<template>
  <ContentWrap v-loading="loading" :title="t('common.profile')">
    <div v-if="profile" class="grid gap-6 p-3 lg:grid-cols-2">
      <section>
        <ElDescriptions :column="1" class="mb-4">
          <ElDescriptionsItem :label="t('profile.user.username')">{{
            profile.username
          }}</ElDescriptionsItem>
          <ElDescriptionsItem :label="t('profile.user.dept')">{{
            profile.dept?.name || '—'
          }}</ElDescriptionsItem>
          <ElDescriptionsItem :label="t('profile.user.mobile')">{{
            profile.mobile || '—'
          }}</ElDescriptionsItem>
        </ElDescriptions>
        <ElForm
          ref="profileFormRef"
          label-position="top"
          :model="profileForm"
          :rules="profileRules"
          @submit.prevent="saveProfile"
        >
          <ElFormItem :label="t('profile.user.nickname')" prop="nickname">
            <ElInput v-model="profileForm.nickname" :maxlength="30" autocomplete="nickname" />
          </ElFormItem>
          <ElFormItem :label="t('profile.user.email')" prop="email">
            <ElInput v-model="profileForm.email" :maxlength="50" autocomplete="email" />
          </ElFormItem>
          <ElButton type="primary" native-type="submit" :loading="savingProfile">{{
            t('common.save')
          }}</ElButton>
        </ElForm>
      </section>
      <section>
        <h2 class="mb-4 mt-0 text-base font-semibold">{{ t('profile.info.resetPwd') }}</h2>
        <ElForm
          ref="passwordFormRef"
          label-position="top"
          :model="passwordForm"
          :rules="passwordRules"
          @submit.prevent="savePassword"
        >
          <ElFormItem :label="t('profile.password.oldPassword')" prop="oldPassword">
            <ElInput
              v-model="passwordForm.oldPassword"
              type="password"
              autocomplete="current-password"
              show-password
            />
          </ElFormItem>
          <ElFormItem :label="t('profile.password.newPassword')" prop="newPassword">
            <ElInput
              v-model="passwordForm.newPassword"
              type="password"
              autocomplete="new-password"
              show-password
            />
          </ElFormItem>
          <ElFormItem :label="t('profile.password.confirmPassword')" prop="confirmPassword">
            <ElInput
              v-model="passwordForm.confirmPassword"
              type="password"
              autocomplete="new-password"
              show-password
            />
          </ElFormItem>
          <ElButton type="primary" native-type="submit" :loading="savingPassword">{{
            t('common.save')
          }}</ElButton>
        </ElForm>
      </section>
    </div>
    <div v-else class="min-h-24 p-3">
      <ElButton v-if="!loading" @click="loadProfile">{{ t('common.reload') }}</ElButton>
    </div>
  </ContentWrap>
</template>
