import type { Directive } from 'vue'
import { useAuthStore } from '@/stores/auth'

function apply(el: HTMLElement, value?: string | string[]): void {
  const auth = useAuthStore()
  if (!auth.hasPerm(value)) {
    el.style.display = 'none'
    el.setAttribute('data-perm-hidden', 'true')
  } else if (el.getAttribute('data-perm-hidden') === 'true') {
    el.style.display = ''
    el.removeAttribute('data-perm-hidden')
  }
}

export const permission: Directive<HTMLElement, string | string[] | undefined> = {
  mounted(el, binding) {
    apply(el, binding.value)
  },
  updated(el, binding) {
    apply(el, binding.value)
  }
}
