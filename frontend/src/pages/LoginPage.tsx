import { useState, type FormEvent } from 'react'
import { Link, useLocation } from 'react-router'
import { login } from '../api/auth'
import { getErrorMessage } from '../api/error'
import Button from '../components/Button'
import TextField from '../components/TextField'
import { useAuthStore } from '../store/useAuthStore'
import './LoginPage.css'

// 회원가입 화면이 가입한 이메일을 넘겨주면 이메일 칸을 채우고 안내를 보여 준다.
interface SignupState {
  signedUpEmail?: string
}

interface FieldErrors {
  email?: string
  password?: string
}

function validate(email: string, password: string): FieldErrors {
  const errors: FieldErrors = {}
  if (!email.trim()) errors.email = '이메일을 입력해 주세요.'
  if (!password) errors.password = '비밀번호를 입력해 주세요.'
  return errors
}

export default function LoginPage() {
  const saveToken = useAuthStore((state) => state.login)
  const signedUpEmail = (useLocation().state as SignupState | null)?.signedUpEmail
  const [email, setEmail] = useState(signedUpEmail ?? '')
  const [password, setPassword] = useState('')
  const [errors, setErrors] = useState<FieldErrors>({})
  const [submitting, setSubmitting] = useState(false)

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const fieldErrors = validate(email, password)
    setErrors(fieldErrors)
    if (fieldErrors.email || fieldErrors.password) return

    setSubmitting(true)
    try {
      const { accessToken } = await login({ email: email.trim(), password })
      saveToken(accessToken)
    } catch (error) {
      setErrors({ password: getErrorMessage(error, '이메일 또는 비밀번호가 올바르지 않습니다.') })
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="login-page">
      <form className="login-page__card" onSubmit={handleSubmit} noValidate>
        <div className="login-page__brand">
          <h1 className="login-page__title">
            <img src="/officemate-logo-stacked.svg" alt="OfficeMate" />
          </h1>
          <p className="login-page__subtitle">사내 계정으로 로그인하세요.</p>
        </div>

        {signedUpEmail && (
          <p className="login-page__notice" role="status">
            회원가입이 완료되었습니다. 비밀번호를 입력해 로그인하세요.
          </p>
        )}

        <div className="login-page__fields">
          <TextField
            label="이메일"
            type="email"
            autoComplete="username"
            placeholder="kim@officemate.com"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            error={errors.email}
          />
          <TextField
            label="비밀번호"
            type="password"
            autoComplete="current-password"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            error={errors.password}
          />
        </div>

        <Button type="submit" fullWidth disabled={submitting}>
          {submitting ? '로그인 중…' : '로그인'}
        </Button>

        <p className="login-page__footer">
          계정이 없나요? <Link to="/signup">회원가입</Link>
        </p>
      </form>
    </main>
  )
}
