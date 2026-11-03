import { type Ref, onBeforeUnmount, watch } from 'vue'

const FOCUSABLE_SELECTOR = [
  'a[href]',
  'area[href]',
  'input:not([disabled]):not([type="hidden"])',
  'select:not([disabled])',
  'textarea:not([disabled])',
  'button:not([disabled])',
  'iframe',
  'object',
  'embed',
  '[contenteditable]',
  '[tabindex]:not([tabindex="-1"])',
].join(',')

export function useFocusTrap(
  containerRef: Ref<HTMLElement | null | undefined>,
  active: Ref<boolean>,
) {
  let previouslyFocused: HTMLElement | null = null

  function getFocusableElements(): HTMLElement[] {
    if (!containerRef.value) return []
    const elements = Array.from(
      containerRef.value.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR),
    )
    return elements.filter(
      (el) =>
        el.tabIndex !== -1 &&
        !el.hasAttribute('disabled') &&
        el.getAttribute('aria-hidden') !== 'true' &&
        el.offsetParent !== null,
    )
  }

  function handleKeyDown(event: KeyboardEvent) {
    if (!active.value || event.key !== 'Tab') return

    const focusables = getFocusableElements()
    if (focusables.length === 0) {
      event.preventDefault()
      containerRef.value?.focus()
      return
    }

    const first = focusables[0]
    const last = focusables[focusables.length - 1]

    if (event.shiftKey) {
      if (
        document.activeElement === first ||
        !containerRef.value?.contains(document.activeElement)
      ) {
        event.preventDefault()
        last?.focus()
      }
    } else {
      if (
        document.activeElement === last ||
        !containerRef.value?.contains(document.activeElement)
      ) {
        event.preventDefault()
        first?.focus()
      }
    }
  }

  watch(active, (isActive) => {
    if (isActive) {
      previouslyFocused = document.activeElement as HTMLElement | null
      window.addEventListener('keydown', handleKeyDown)
      // Focus first element on next tick/frame
      requestAnimationFrame(() => {
        if (!active.value) return
        const focusables = getFocusableElements()
        if (focusables.length > 0 && focusables[0]) {
          focusables[0].focus()
        } else if (containerRef.value) {
          containerRef.value.setAttribute('tabindex', '-1')
          containerRef.value.focus()
        }
      })
    } else {
      window.removeEventListener('keydown', handleKeyDown)
      if (previouslyFocused && typeof previouslyFocused.focus === 'function') {
        previouslyFocused.focus()
      }
      previouslyFocused = null
    }
  })

  onBeforeUnmount(() => {
    window.removeEventListener('keydown', handleKeyDown)
  })
}
