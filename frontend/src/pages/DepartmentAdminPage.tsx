import { useEffect, useRef, useState, type FormEvent } from 'react'
import {
  assignManager,
  createDepartment,
  deleteDepartment,
  fetchDepartments,
  fetchDepartmentUsers,
  removeManager,
  updateDepartment,
  type Department,
} from '../api/department'
import type { Employee } from '../api/employee'
import { getErrorMessage } from '../api/error'
import Button from '../components/Button'
import Card from '../components/Card'
import PageHeader from '../components/PageHeader'
import TextField from '../components/TextField'
import './DepartmentAdminPage.css'

interface Feedback {
  type: 'success' | 'error'
  text: string
}

interface FieldErrors {
  name?: string
  phone?: string
}

// 백엔드 DepartmentRequest의 @NotBlank, @Size와 같은 기준
function validate(name: string, phone: string): FieldErrors {
  const errors: FieldErrors = {}
  if (!name.trim()) errors.name = '부서 이름을 입력해 주세요.'
  else if (name.trim().length > 50) errors.name = '부서 이름은 50자 이하여야 합니다.'
  if (phone.trim().length > 20) errors.phone = '연락처는 20자 이하여야 합니다.'
  return errors
}

export default function DepartmentAdminPage() {
  const [departments, setDepartments] = useState<Department[]>([])
  const [loading, setLoading] = useState(true)
  const [feedback, setFeedback] = useState<Feedback | null>(null)
  const [busy, setBusy] = useState(false)

  // 수정 중인 부서 id. null이면 새 부서 추가 폼이다.
  const [editingId, setEditingId] = useState<number | null>(null)
  const [name, setName] = useState('')
  const [phone, setPhone] = useState('')
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})

  // 부서원 패널
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [members, setMembers] = useState<Employee[]>([])
  const [membersLoading, setMembersLoading] = useState(false)

  const loadDepartments = async () => {
    try {
      setDepartments(await fetchDepartments())
    } catch (error) {
      setFeedback({ type: 'error', text: getErrorMessage(error) })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    fetchDepartments()
      .then(setDepartments)
      .catch((error) => setFeedback({ type: 'error', text: getErrorMessage(error) }))
      .finally(() => setLoading(false))
  }, [])

  const resetForm = () => {
    setEditingId(null)
    setName('')
    setPhone('')
    setFieldErrors({})
  }

  const startEdit = (department: Department) => {
    setEditingId(department.id)
    setName(department.name)
    setPhone(department.phone ?? '')
    setFieldErrors({})
    setFeedback(null)
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const errors = validate(name, phone)
    setFieldErrors(errors)
    if (errors.name || errors.phone) return

    const request = { name: name.trim(), phone: phone.trim() || null }
    setBusy(true)
    try {
      if (editingId === null) {
        await createDepartment(request)
        setFeedback({ type: 'success', text: `${request.name}을(를) 추가했습니다.` })
      } else {
        await updateDepartment(editingId, request)
        setFeedback({ type: 'success', text: `${request.name} 정보를 수정했습니다.` })
      }
      resetForm()
      await loadDepartments()
    } catch (error) {
      // 실패하면 입력값을 그대로 둔다(예: 409 DUPLICATE_DEPARTMENT_NAME).
      setFeedback({ type: 'error', text: getErrorMessage(error) })
    } finally {
      setBusy(false)
    }
  }

  const handleDelete = async (department: Department) => {
    if (!window.confirm(`${department.name}을(를) 삭제할까요?`)) return
    setBusy(true)
    try {
      await deleteDepartment(department.id)
      setFeedback({ type: 'success', text: `${department.name}을(를) 삭제했습니다.` })
      if (editingId === department.id) resetForm()
      if (selectedId === department.id) setSelectedId(null)
      await loadDepartments()
    } catch (error) {
      // 직원이 있는 부서는 409 DEPARTMENT_HAS_USERS 메시지가 그대로 보인다.
      setFeedback({ type: 'error', text: getErrorMessage(error) })
    } finally {
      setBusy(false)
    }
  }

  // 부서를 빠르게 바꿔 누르면 늦게 온 이전 부서의 직원 목록을 버린다.
  const latestMembersId = useRef<number | null>(null)
  const loadMembers = async (departmentId: number) => {
    latestMembersId.current = departmentId
    setMembersLoading(true)
    try {
      const result = await fetchDepartmentUsers(departmentId)
      if (latestMembersId.current === departmentId) setMembers(result)
    } catch (error) {
      if (latestMembersId.current !== departmentId) return
      setMembers([])
      setFeedback({ type: 'error', text: getErrorMessage(error) })
    } finally {
      if (latestMembersId.current === departmentId) setMembersLoading(false)
    }
  }

  const toggleMembers = (department: Department) => {
    if (selectedId === department.id) {
      latestMembersId.current = null
      setSelectedId(null)
      return
    }
    setSelectedId(department.id)
    setMembers([])
    loadMembers(department.id)
  }

  const handleAssign = async (department: Department, member: Employee) => {
    const message = department.managerName
      ? `${department.name} 부서장을 ${department.managerName}에서 ${member.name}(으)로 바꿀까요?`
      : `${member.name}을(를) ${department.name} 부서장으로 지정할까요?`
    if (!window.confirm(message)) return
    setBusy(true)
    try {
      await assignManager(department.id, member.id)
      setFeedback({ type: 'success', text: `${member.name}을(를) 부서장으로 지정했습니다.` })
      await loadDepartments()
    } catch (error) {
      setFeedback({ type: 'error', text: getErrorMessage(error) })
    } finally {
      setBusy(false)
    }
  }

  const handleRemoveManager = async (department: Department) => {
    if (!window.confirm(`${department.name}의 부서장(${department.managerName})을 해제할까요?`)) {
      return
    }
    setBusy(true)
    try {
      await removeManager(department.id)
      setFeedback({ type: 'success', text: `${department.name}의 부서장을 해제했습니다.` })
      await loadDepartments()
    } catch (error) {
      setFeedback({ type: 'error', text: getErrorMessage(error) })
    } finally {
      setBusy(false)
    }
  }

  // 부서장 지정·해제 뒤 목록을 다시 받으면 패널의 부서장 표시도 함께 바뀐다.
  const selected = departments.find((department) => department.id === selectedId)

  return (
    <>
      <PageHeader title="부서 관리" description="부서를 추가·수정·삭제하고 부서장을 지정합니다." />

      <Card>
        <form className="department-admin__form" onSubmit={handleSubmit} noValidate>
          <h2 className="department-admin__title">
            {editingId === null ? '부서 추가' : '부서 수정'}
          </h2>
          <div className="department-admin__fields">
            <TextField
              label="부서 이름"
              placeholder="기획팀"
              maxLength={50}
              value={name}
              onChange={(event) => setName(event.target.value)}
              error={fieldErrors.name}
            />
            <TextField
              label="연락처"
              placeholder="02-100-6000"
              maxLength={20}
              value={phone}
              onChange={(event) => setPhone(event.target.value)}
              error={fieldErrors.phone}
            />
          </div>
          <div className="department-admin__actions">
            <Button type="submit" disabled={busy}>
              {editingId === null ? '추가' : '저장'}
            </Button>
            {editingId !== null && (
              <Button variant="secondary" onClick={resetForm} disabled={busy}>
                취소
              </Button>
            )}
          </div>
        </form>
      </Card>

      {feedback && (
        <p className={`department-admin__feedback department-admin__feedback--${feedback.type}`}>
          {feedback.text}
        </p>
      )}

      <Card className="department-admin__list">
        <h2 className="department-admin__title">부서 목록</h2>
        {loading ? (
          <p className="department-admin__empty">불러오는 중…</p>
        ) : departments.length === 0 ? (
          <p className="department-admin__empty">
            등록된 부서가 없습니다. 위에서 부서를 추가해 주세요.
          </p>
        ) : (
          <div className="department-admin__table-wrap">
            <table className="department-admin__table">
              <thead>
                <tr>
                  <th>부서 이름</th>
                  <th>연락처</th>
                  <th>부서장</th>
                  <th aria-label="관리" />
                </tr>
              </thead>
              <tbody>
                {departments.map((department) => (
                  <tr
                    key={department.id}
                    className={
                      department.id === selectedId ? 'department-admin__row--selected' : undefined
                    }
                  >
                    <td>{department.name}</td>
                    <td>{department.phone ?? '-'}</td>
                    <td>{department.managerName ?? '-'}</td>
                    <td className="department-admin__row-actions">
                      <Button variant="secondary" onClick={() => toggleMembers(department)}>
                        {department.id === selectedId ? '부서원 닫기' : '부서원·부서장'}
                      </Button>
                      <Button
                        variant="secondary"
                        onClick={() => startEdit(department)}
                        disabled={busy}
                      >
                        수정
                      </Button>
                      <Button
                        variant="secondary"
                        className="department-admin__danger"
                        onClick={() => handleDelete(department)}
                        disabled={busy}
                      >
                        삭제
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      {selected && (
        <Card className="department-admin__members">
          <div className="department-admin__members-header">
            <h2 className="department-admin__title">
              {selected.name} 부서원
              <span className="department-admin__manager">
                부서장 {selected.managerName ?? '없음'}
              </span>
            </h2>
            {selected.managerId !== null && (
              <Button
                variant="secondary"
                className="department-admin__danger"
                onClick={() => handleRemoveManager(selected)}
                disabled={busy}
              >
                부서장 해제
              </Button>
            )}
          </div>
          {membersLoading ? (
            <p className="department-admin__empty">불러오는 중…</p>
          ) : members.length === 0 ? (
            <p className="department-admin__empty">
              이 부서에 소속된 직원이 없어 부서장을 지정할 수 없습니다.
            </p>
          ) : (
            <div className="department-admin__table-wrap">
              <table className="department-admin__table">
                <thead>
                  <tr>
                    <th>이름</th>
                    <th>이메일</th>
                    <th>연락처</th>
                    <th aria-label="부서장 지정" />
                  </tr>
                </thead>
                <tbody>
                  {members.map((member) => (
                    <tr key={member.id}>
                      <td>{member.name}</td>
                      <td>{member.email}</td>
                      <td>{member.phone ?? '-'}</td>
                      <td className="department-admin__row-actions">
                        {member.id === selected.managerId ? (
                          <span className="department-admin__badge">부서장</span>
                        ) : (
                          <Button
                            variant="secondary"
                            onClick={() => handleAssign(selected, member)}
                            disabled={busy}
                          >
                            부서장으로 지정
                          </Button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      )}
    </>
  )
}
