import { useEffect, useState, type FormEvent } from 'react'
import { fetchDepartments, type Department } from '../api/department'
import { searchEmployees, type Employee, type EmployeeSearchParams } from '../api/employee'
import { getErrorMessage } from '../api/error'
import Button from '../components/Button'
import Card from '../components/Card'
import PageHeader from '../components/PageHeader'
import TextField from '../components/TextField'
import './EmployeePage.css'

export default function EmployeePage() {
  const [departments, setDepartments] = useState<Department[]>([])
  const [name, setName] = useState('')
  const [departmentId, setDepartmentId] = useState('')
  const [employees, setEmployees] = useState<Employee[]>([])
  // 마지막으로 검색한 부서. 선택만 바꾸고 검색하지 않았을 때 연락처가 먼저 바뀌지 않게 따로 둔다.
  const [searchedDepartmentId, setSearchedDepartmentId] = useState<number | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const runSearch = async (params: EmployeeSearchParams) => {
    setLoading(true)
    setError('')
    try {
      setEmployees(await searchEmployees(params))
      setSearchedDepartmentId(params.departmentId ?? null)
    } catch (searchError) {
      setError(getErrorMessage(searchError))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    // 부서 목록을 못 받아도 이름 검색은 쓸 수 있게 따로 처리한다.
    fetchDepartments()
      .then(setDepartments)
      .catch(() => setDepartments([]))
    // 처음에는 조건 없이 전체 직원을 보여 준다.
    searchEmployees({})
      .then(setEmployees)
      .catch((searchError) => setError(getErrorMessage(searchError)))
      .finally(() => setLoading(false))
  }, [])

  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const trimmed = name.trim()
    runSearch({
      name: trimmed || undefined,
      departmentId: departmentId ? Number(departmentId) : undefined,
    })
  }

  const handleReset = () => {
    setName('')
    setDepartmentId('')
    runSearch({})
  }

  const searchedDepartment = departments.find((item) => item.id === searchedDepartmentId)

  return (
    <>
      <PageHeader title="직원 찾기" description="이름이나 부서로 동료의 연락처를 찾습니다." />

      <Card>
        <form className="employee-page__search" onSubmit={handleSubmit}>
          <TextField
            label="이름"
            placeholder="이름 일부만 입력해도 됩니다"
            value={name}
            onChange={(event) => setName(event.target.value)}
          />
          <div className="text-field">
            <label className="text-field__label" htmlFor="employee-department">
              부서
            </label>
            <select
              id="employee-department"
              className="text-field__input"
              value={departmentId}
              onChange={(event) => setDepartmentId(event.target.value)}
            >
              <option value="">전체 부서</option>
              {departments.map((department) => (
                <option key={department.id} value={department.id}>
                  {department.name}
                </option>
              ))}
            </select>
          </div>
          <div className="employee-page__actions">
            <Button type="submit" disabled={loading}>
              검색
            </Button>
            <Button variant="secondary" onClick={handleReset} disabled={loading}>
              초기화
            </Button>
          </div>
        </form>
      </Card>

      {searchedDepartment && (
        <p className="employee-page__contact">
          <strong>{searchedDepartment.name}</strong> 대표 번호 {searchedDepartment.phone ?? '-'}
          {' · '}부서장 {searchedDepartment.managerName ?? '없음'}
        </p>
      )}

      <Card className="employee-page__result">
        {error ? (
          <p className="employee-page__error">{error}</p>
        ) : loading ? (
          <p className="employee-page__empty">불러오는 중…</p>
        ) : employees.length === 0 ? (
          <p className="employee-page__empty">조건에 맞는 직원이 없습니다.</p>
        ) : (
          <>
            <p className="employee-page__count">{employees.length}명</p>
            <div className="employee-page__table-wrap">
              <table className="employee-page__table">
                <thead>
                  <tr>
                    <th>이름</th>
                    <th>부서</th>
                    <th>이메일</th>
                    <th>연락처</th>
                  </tr>
                </thead>
                <tbody>
                  {employees.map((employee) => (
                    <tr key={employee.id}>
                      <td>{employee.name}</td>
                      <td>{employee.departmentName ?? '-'}</td>
                      <td>{employee.email}</td>
                      <td>{employee.phone ?? '-'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </>
        )}
      </Card>
    </>
  )
}
