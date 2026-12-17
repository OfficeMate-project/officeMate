import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react'
import {
  deleteRegulation,
  fetchRegulations,
  REGULATION_CATEGORIES,
  searchRegulations,
  uploadRegulation,
  type RegulationCategory,
  type RegulationDocument,
  type RegulationSearchResult,
} from '../api/regulation'
import { getErrorMessage } from '../api/error'
import Button from '../components/Button'
import Card from '../components/Card'
import PageHeader from '../components/PageHeader'
import TextField from '../components/TextField'
import { useIsAdmin } from '../store/useAuthStore'
import './RegulationPage.css'

function formatDateTime(value: string) {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString('ko-KR', { dateStyle: 'medium', timeStyle: 'short' })
}

function CategoryOptions() {
  return REGULATION_CATEGORIES.map((category) => (
    <option key={category.code} value={category.code}>
      {category.label}
    </option>
  ))
}

export default function RegulationPage() {
  const isAdmin = useIsAdmin()

  const [documents, setDocuments] = useState<RegulationDocument[]>([])
  const [listLoading, setListLoading] = useState(true)
  const [listError, setListError] = useState('')
  const [deletingId, setDeletingId] = useState<number | null>(null)

  const fileInputRef = useRef<HTMLInputElement>(null)
  const [file, setFile] = useState<File | null>(null)
  const [uploadCategory, setUploadCategory] = useState<RegulationCategory>('HR')
  const [uploading, setUploading] = useState(false)
  const [uploadError, setUploadError] = useState('')

  const [question, setQuestion] = useState('')
  const [searchCategory, setSearchCategory] = useState<RegulationCategory | ''>('')
  const [searching, setSearching] = useState(false)
  const [searchError, setSearchError] = useState('')
  // null이면 아직 검색하지 않은 상태, 빈 배열이면 결과 없음
  const [results, setResults] = useState<RegulationSearchResult[] | null>(null)

  const loadDocuments = useCallback(async () => {
    try {
      setDocuments(await fetchRegulations())
      setListError('')
    } catch (error) {
      setListError(getErrorMessage(error, '문서 목록을 불러오지 못했습니다.'))
    } finally {
      setListLoading(false)
    }
  }, [])

  useEffect(() => {
    // 마운트 때 한 번 목록을 받는다.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void loadDocuments()
  }, [loadDocuments])

  const handleFileChange = (selected: File | null) => {
    setUploadError('')
    if (selected && !selected.name.toLowerCase().endsWith('.txt')) {
      setFile(null)
      if (fileInputRef.current) fileInputRef.current.value = ''
      setUploadError('txt 파일만 올릴 수 있습니다.')
      return
    }
    setFile(selected)
  }

  const handleUpload = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!file) {
      setUploadError('올릴 파일을 골라 주세요.')
      return
    }
    setUploading(true)
    setUploadError('')
    try {
      await uploadRegulation(file, uploadCategory)
      setFile(null)
      if (fileInputRef.current) fileInputRef.current.value = ''
      await loadDocuments()
    } catch (error) {
      setUploadError(getErrorMessage(error, '문서를 올리지 못했습니다.'))
    } finally {
      setUploading(false)
    }
  }

  const handleDelete = async (target: RegulationDocument) => {
    if (
      !window.confirm(
        `"${target.fileName}" 문서를 삭제할까요?\n검색에서도 더 이상 나오지 않습니다.`,
      )
    )
      return
    setDeletingId(target.id)
    try {
      await deleteRegulation(target.id)
      // 지운 문서의 조각이 이전 검색 결과에 남아 보이지 않게 한다.
      setResults((prev) => prev && prev.filter((result) => result.documentId !== target.id))
      await loadDocuments()
    } catch (error) {
      setListError(getErrorMessage(error, '문서를 삭제하지 못했습니다.'))
    } finally {
      setDeletingId(null)
    }
  }

  const handleSearch = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const trimmed = question.trim()
    if (!trimmed) {
      setSearchError('검색할 질문을 입력해 주세요.')
      return
    }
    setSearching(true)
    setSearchError('')
    try {
      setResults(await searchRegulations(trimmed, searchCategory || undefined))
    } catch (error) {
      setSearchError(getErrorMessage(error, '검색하지 못했습니다.'))
    } finally {
      setSearching(false)
    }
  }

  return (
    <>
      <PageHeader title="규정 문서" description="사내 규정 문서 목록과 검색 테스트입니다." />

      <div className="regulation-page__sections">
        {isAdmin && (
          <Card>
            <h2 className="regulation-page__section-title">문서 올리기</h2>
            <form className="regulation-page__form" onSubmit={handleUpload} noValidate>
              <div className="regulation-page__field">
                <label className="regulation-page__label" htmlFor="regulation-file">
                  파일 (txt)
                </label>
                <input
                  id="regulation-file"
                  ref={fileInputRef}
                  className="regulation-page__file"
                  type="file"
                  accept=".txt"
                  onChange={(event) => handleFileChange(event.target.files?.[0] ?? null)}
                />
              </div>
              <div className="regulation-page__field">
                <label className="regulation-page__label" htmlFor="regulation-upload-category">
                  분류
                </label>
                <select
                  id="regulation-upload-category"
                  className="regulation-page__select"
                  value={uploadCategory}
                  onChange={(event) => setUploadCategory(event.target.value as RegulationCategory)}
                >
                  <CategoryOptions />
                </select>
              </div>
              <Button type="submit" disabled={uploading || !file}>
                {uploading ? '올리는 중…' : '올리기'}
              </Button>
            </form>
            {uploading && (
              <p className="regulation-page__hint">
                문서를 검색용으로 처리하는 중입니다. 잠시만 기다려 주세요.
              </p>
            )}
            {uploadError && (
              <p className="regulation-page__error" role="alert">
                {uploadError}
              </p>
            )}
          </Card>
        )}

        <Card>
          <h2 className="regulation-page__section-title">문서 목록</h2>
          {listError && (
            <p className="regulation-page__error" role="alert">
              {listError}
            </p>
          )}
          {listLoading ? (
            <p className="regulation-page__empty">불러오는 중…</p>
          ) : documents.length === 0 ? (
            !listError && <p className="regulation-page__empty">아직 올린 규정 문서가 없습니다.</p>
          ) : (
            <div className="regulation-page__table-wrap">
              <table className="regulation-page__table">
                <thead>
                  <tr>
                    <th>파일 이름</th>
                    <th>분류</th>
                    <th>올린 시각</th>
                    {isAdmin && <th aria-label="삭제" />}
                  </tr>
                </thead>
                <tbody>
                  {documents.map((doc) => (
                    <tr key={doc.id}>
                      <td>{doc.fileName}</td>
                      <td>{doc.categoryLabel}</td>
                      <td>{formatDateTime(doc.uploadedAt)}</td>
                      {isAdmin && (
                        <td className="regulation-page__actions">
                          <Button
                            variant="secondary"
                            disabled={deletingId === doc.id}
                            onClick={() => handleDelete(doc)}
                          >
                            {deletingId === doc.id ? '삭제 중…' : '삭제'}
                          </Button>
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>

        <Card>
          <h2 className="regulation-page__section-title">검색 테스트</h2>
          <form className="regulation-page__form" onSubmit={handleSearch} noValidate>
            <div className="regulation-page__field regulation-page__field--grow">
              <TextField
                label="질문"
                placeholder="예: 회의실은 몇 시까지 예약할 수 있어?"
                value={question}
                onChange={(event) => setQuestion(event.target.value)}
              />
            </div>
            <div className="regulation-page__field">
              <label className="regulation-page__label" htmlFor="regulation-search-category">
                분류
              </label>
              <select
                id="regulation-search-category"
                className="regulation-page__select"
                value={searchCategory}
                onChange={(event) =>
                  setSearchCategory(event.target.value as RegulationCategory | '')
                }
              >
                <option value="">전체</option>
                <CategoryOptions />
              </select>
            </div>
            <Button type="submit" disabled={searching}>
              {searching ? '검색 중…' : '검색'}
            </Button>
          </form>
          {searchError && (
            <p className="regulation-page__error" role="alert">
              {searchError}
            </p>
          )}
          {results &&
            (results.length === 0 ? (
              <p className="regulation-page__empty">찾은 문단이 없습니다.</p>
            ) : (
              <ul className="regulation-page__results">
                {results.map((result, index) => (
                  <li key={`${result.documentId}-${index}`} className="regulation-page__result">
                    <div className="regulation-page__result-head">
                      <span className="regulation-page__result-file">{result.fileName}</span>
                      <span className="regulation-page__badge">{result.categoryLabel}</span>
                      <span className="regulation-page__score">점수 {result.score.toFixed(3)}</span>
                    </div>
                    <p className="regulation-page__result-content">{result.content}</p>
                  </li>
                ))}
              </ul>
            ))}
        </Card>
      </div>
    </>
  )
}
