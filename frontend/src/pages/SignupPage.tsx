import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { signup } from '../api/auth'
import { getErrorMessage } from '../api/error'
import Button from '../components/Button'
import TextField from '../components/TextField'
import './LoginPage.css'

interface SignupForm {
  email: string
  password: string
  passwordConfirm: string
  name: string
  phone: string
}

type FieldErrors = Partial<Record<keyof SignupForm, string>>

const EMPTY_FORM: SignupForm = { email: '', password: '', passwordConfirm: '', name: '', phone: '' }
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

// 길이 제한은 백엔드 SignupRequest의 @Size와 같게 맞춘다.
function validate(form: SignupForm): FieldErrors {
  const errors: FieldErrors = {}
  const email = form.email.trim()
  if (!email) errors.email = '이메일을 입력해 주세요.'
  else if (!EMAIL_PATTERN.test(email)) errors.email = '이메일 형식이 올바르지 않습니다.'
  else if (email.length > 100) errors.email = '이메일은 100자 이하여야 합니다.'

  if (form.password.length < 8 || form.password.length > 50) {
    errors.password = '비밀번호는 8자 이상 50자 이하여야 합니다.'
  }
  if (form.passwordConfirm !== form.password)
    errors.passwordConfirm = '비밀번호가 일치하지 않습니다.'

  const name = form.name.trim()
  if (!name) errors.name = '이름을 입력해 주세요.'
  else if (name.length > 30) errors.name = '이름은 30자 이하여야 합니다.'

  if (form.phone.trim().length > 20) errors.phone = '연락처는 20자 이하여야 합니다.'
  return errors
}

export default function SignupPage() {
  const navigate = useNavigate()
  const [form, setForm] = useState<SignupForm>(EMPTY_FORM)
  const [errors, setErrors] = useState<FieldErrors>({})
  const [formError, setFormError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const change = (key: keyof SignupForm) => (event: { target: { value: string } }) =>
    setForm((prev) => ({ ...prev, [key]: event.target.value }))

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const fieldErrors = validate(form)
    setErrors(fieldErrors)
    setFormError('')
    if (Object.keys(fieldErrors).length > 0) return

    setSubmitting(true)
    try {
      const email = form.email.trim()
      const phone = form.phone.trim()
      await signup({
        email,
        password: form.password,
        name: form.name.trim(),
        phone: phone || undefined,
      })
      navigate('/login', { replace: true, state: { signedUpEmail: email } })
    } catch (error) {
      setFormError(getErrorMessage(error, '회원가입에 실패했습니다.'))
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
          <p className="login-page__subtitle">새 계정을 만드세요. 부서는 관리자가 지정합니다.</p>
        </div>

        <div className="login-page__fields">
          <TextField
            label="이메일"
            type="email"
            autoComplete="username"
            placeholder="kim@officemate.com"
            value={form.email}
            onChange={change('email')}
            error={errors.email}
          />
          <TextField
            label="비밀번호"
            type="password"
            autoComplete="new-password"
            placeholder="8자 이상"
            value={form.password}
            onChange={change('password')}
            error={errors.password}
          />
          <TextField
            label="비밀번호 확인"
            type="password"
            autoComplete="new-password"
            value={form.passwordConfirm}
            onChange={change('passwordConfirm')}
            error={errors.passwordConfirm}
          />
          <TextField
            label="이름"
            autoComplete="name"
            value={form.name}
            onChange={change('name')}
            error={errors.name}
          />
          <TextField
            label="연락처 (선택)"
            type="tel"
            autoComplete="tel"
            placeholder="010-1234-5678"
            value={form.phone}
            onChange={change('phone')}
            error={errors.phone}
          />
        </div>

        {formError && (
          <p className="text-field__error" role="alert">
            {formError}
          </p>
        )}

        <Button type="submit" fullWidth disabled={submitting}>
          {submitting ? '가입 중…' : '회원가입'}
        </Button>

        <p className="login-page__footer">
          이미 계정이 있나요? <Link to="/login">로그인</Link>
        </p>
      </form>
    </main>
  )
}
