import { onBeforeUnmount, onMounted } from 'vue'

const REVEAL_SELECTOR = ':scope > section, :scope > footer'
const HERO_SELECTOR = '.landing-hero'

/**
 * 首页滚动视差与轻盈浮动动效。
 *
 * 1. 基于 IntersectionObserver 的分区单次渐入（只写 class `is-in`）；
 * 2. 基于 requestAnimationFrame 的平滑视差位移（仅写 CSS 自定义属性，由 GPU transform 合成）；
 * 3. 支持 `[data-float-speed]` 元素的下滑相对浮动偏移；
 * 4. 在 prefers-reduced-motion 下退化为静默完整显示。
 */
export function useScrollReveal() {
  let observer: IntersectionObserver | null = null
  let scopeEl: HTMLElement | null = null
  let floatNodes: Array<{ el: HTMLElement; speed: number }> = []
  let frame = 0

  function updateMotion() {
    frame = 0
    const scrolled = window.scrollY || 0
    const doc = document.documentElement
    const scrollable = doc.scrollHeight - window.innerHeight
    const progress = scrollable > 0 ? Math.min(1, Math.max(0, scrolled / scrollable)) : 0
    doc.style.setProperty('--scroll-progress', progress.toFixed(4))

    if (scopeEl) {
      const heroT = Math.min(scrolled, 720) / 720
      scopeEl.style.setProperty('--hero-copy-shift', `${(-18 * heroT).toFixed(2)}px`)
      scopeEl.style.setProperty('--hero-copy-fade', (1 - 0.16 * heroT).toFixed(3))
      scopeEl.style.setProperty('--hero-shift', `${(26 * heroT).toFixed(2)}px`)
      scopeEl.style.setProperty('--hero-layer-a', `${(-20 * heroT).toFixed(2)}px`)
      scopeEl.style.setProperty('--hero-layer-b', `${(14 * heroT).toFixed(2)}px`)
      scopeEl.style.setProperty('--hero-layer-c', `${(-32 * heroT).toFixed(2)}px`)
    }

    const vh = window.innerHeight || 900
    for (const item of floatNodes) {
      const rect = item.el.getBoundingClientRect()
      // 相对视口中心归一化位置 [-1, 1]
      const center = rect.top + rect.height * 0.5
      const rel = Math.max(-1.2, Math.min(1.2, (center - vh * 0.5) / (vh * 0.65)))
      const y = rel * item.speed
      item.el.style.setProperty('--float-y', `${y.toFixed(2)}px`)
    }
  }

  function onScroll() {
    if (frame) return
    frame = requestAnimationFrame(updateMotion)
  }

  onMounted(() => {
    scopeEl = document.querySelector<HTMLElement>('.landing-page')
    if (!scopeEl) return

    const targets = Array.from(scopeEl.querySelectorAll<HTMLElement>(REVEAL_SELECTOR))
    const hero = scopeEl.querySelector<HTMLElement>(HERO_SELECTOR)
    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches

    if (reduced || typeof IntersectionObserver === 'undefined') {
      targets.forEach((el) => el.classList.add('is-in'))
      return
    }

    floatNodes = Array.from(scopeEl.querySelectorAll<HTMLElement>('[data-float-speed]')).map((el) => ({
      el,
      speed: Number(el.dataset.floatSpeed || '0'),
    }))

    hero?.classList.add('is-in')

    observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (!entry.isIntersecting) return
          const el = entry.target as HTMLElement
          el.classList.add('is-in')
          observer?.unobserve(el)
        })
      },
      { threshold: 0.08, rootMargin: '0px 0px -5% 0px' },
    )

    const viewportH = window.innerHeight
    targets.forEach((el) => {
      if (el === hero) return
      if (el.getBoundingClientRect().top < viewportH * 0.94) {
        el.classList.add('is-in')
        return
      }
      observer?.observe(el)
    })

    window.addEventListener('scroll', onScroll, { passive: true })
    window.addEventListener('resize', onScroll, { passive: true })
    updateMotion()
  })

  onBeforeUnmount(() => {
    observer?.disconnect()
    observer = null
    window.removeEventListener('scroll', onScroll)
    window.removeEventListener('resize', onScroll)
    if (frame) cancelAnimationFrame(frame)
    frame = 0
    floatNodes = []
    scopeEl = null
    document.documentElement.style.removeProperty('--scroll-progress')
  })
}
