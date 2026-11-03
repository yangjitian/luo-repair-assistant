import { ref } from 'vue'

export type ToastTone = 'success' | 'error' | 'info'

export interface ToastMessage {
  id: number
  message: string
  tone: ToastTone
}

const currentToast = ref<ToastMessage | null>(null)
let timer: ReturnType<typeof setTimeout> | null = null
let nextId = 1

export function useToast() {
  function dismiss() {
    if (timer) {
      clearTimeout(timer)
      timer = null
    }
    currentToast.value = null
  }

  function show(message: string, tone: ToastTone = 'info') {
    if (timer) {
      clearTimeout(timer)
      timer = null
    }

    const toast: ToastMessage = {
      id: nextId++,
      message,
      tone,
    }
    currentToast.value = toast

    if (tone === 'success') {
      timer = setTimeout(() => {
        if (currentToast.value?.id === toast.id) {
          dismiss()
        }
      }, 4000)
    }
    // error does not auto-dismiss
  }

  function success(message: string) {
    show(message, 'success')
  }

  function error(message: string) {
    show(message, 'error')
  }

  return {
    current: currentToast,
    show,
    success,
    error,
    dismiss,
  }
}
