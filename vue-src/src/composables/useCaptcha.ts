import { ref, onUnmounted } from 'vue'

const CAPTCHA_PREFIX = 'deenpn'
const CAPTCHA_SCENE_ID = '1p5nzf7f'

let sdkLoaded = false
let loadPromise: Promise<void> | null = null

export function useCaptcha() {
  const captchaVerifyParam = ref<string>('')
  const captchaLoading = ref(false)

  let captchaInstance: any = null
  let resolveCaptcha: ((param: string) => void) | null = null
  let rejectCaptcha: ((err: Error) => void) | null = null
  let verifyBiz: ((param: string) => Promise<boolean>) | null = null

  function loadSDK(): Promise<void> {
    if (sdkLoaded) return Promise.resolve()
    if (loadPromise) return loadPromise
    loadPromise = new Promise((resolve, reject) => {
      const script = document.createElement('script')
      script.src = 'https://o.alicdn.com/captcha-frontend/aliyunCaptcha/AliyunCaptcha.js'
      script.async = true
      script.onload = () => {
        const check = () => {
          if ((window as any).initAliyunCaptcha) {
            sdkLoaded = true
            resolve()
          } else {
            setTimeout(check, 100)
          }
        }
        setTimeout(check, 200)
      }
      script.onerror = () => reject(new Error('验证码 SDK 加载失败'))
      document.head.appendChild(script)
    })
    return loadPromise
  }

  let initialized = false
  let initResolve: (() => void) | null = null

  async function ensureInit() {
    if (initialized) return
    if (initResolve) {
      // 正在初始化中，等待完成
      return new Promise<void>(resolve => {
        const check = () => {
          if (initialized) {
            resolve()
          } else {
            setTimeout(check, 50)
          }
        }
        check()
      })
    }

    return new Promise<void>(async (resolve) => {
      initResolve = resolve
      initialized = true

      await loadSDK()

      const containerEl = document.createElement('div')
      containerEl.id = 'aliyun-captcha-element'
      document.body.appendChild(containerEl)

      ;(window as any).initAliyunCaptcha({
        prefix: CAPTCHA_PREFIX,
        SceneId: CAPTCHA_SCENE_ID,
        mode: 'popup',
        element: '#aliyun-captcha-element',
        captchaVerifyCallback: async (param: string) => {
          console.log('[Captcha] 滑块验证完成, param:', param.substring(0, 30))
          captchaVerifyParam.value = param

          // 如果有业务验证函数，调用它进行验证
          if (verifyBiz) {
            try {
              const ok = await verifyBiz(param)
              if (ok) {
                console.log('[Captcha] 业务验证通过')
                return { captchaResult: true, bizResult: true }
              } else {
                console.log('[Captcha] 业务验证失败，保持弹窗')
                return { captchaResult: false, bizResult: false }
              }
            } catch (e) {
              console.error('[Captcha] 业务验证异常:', e)
              return { captchaResult: false, bizResult: false }
            }
          }

          // 没有业务验证函数，直接返回成功
          return { captchaResult: true, bizResult: true }
        },
        onBizResultCallback: () => {
          // 验证通过，关闭弹窗
          console.log('[Captcha] 验证通过')
          captchaLoading.value = false
          if (resolveCaptcha) resolveCaptcha(captchaVerifyParam.value)
        },
        getInstance: (instance: any) => {
          console.log('[Captcha] 实例已获取')
          captchaInstance = instance
          // 初始化完成，通知等待的 Promise
          if (initResolve) {
            initResolve()
            initResolve = null
          }
        },
        slideStyle: { width: 360, height: 40 },
        language: 'cn',
      })
    })
  }

  /**
   * 显示滑块验证
   * @param bizVerify 可选的业务验证函数，接收 captchaVerifyParam，返回是否验证通过
   *                  如果传入此函数，验证失败时会保持弹窗打开让用户重试
   */
  function showCaptcha(bizVerify?: (param: string) => Promise<boolean>): Promise<string> {
    return new Promise(async (resolve, reject) => {
      try {
        captchaLoading.value = true
        await ensureInit()

        resolveCaptcha = resolve
        rejectCaptcha = reject
        verifyBiz = bizVerify || null

        // 每次调用都重新弹出滑块
        if (captchaInstance && captchaInstance.show) {
          captchaInstance.show()
        }

        // 120秒超时兜底
        setTimeout(() => {
          captchaLoading.value = false
          reject(new Error('验证码操作超时'))
        }, 120000)
      } catch (e: any) {
        captchaLoading.value = false
        reject(e)
      }
    })
  }

  function reset() {
    captchaVerifyParam.value = ''
  }

  onUnmounted(() => {
    if (captchaInstance) {
      try { captchaInstance.destroyCaptcha() } catch {}
      captchaInstance = null
    }
    document.getElementById('aliyun-captcha-element')?.remove()
    document.getElementById('aliyunCaptcha-mask')?.remove()
    document.getElementById('aliyunCaptcha-window-popup')?.remove()
  })

  return { captchaVerifyParam, captchaLoading, showCaptcha, reset }
}
