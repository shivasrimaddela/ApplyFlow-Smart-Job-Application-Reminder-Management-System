import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import api from '../api'
import Navbar from '../components/Navbar'

const EMPTY = {
  companyName: '', jobTitle: '', jobUrl: '', location: '',
  employmentType: 'FULL_TIME', status: 'SAVED',
  appliedDate: '', deadline: '', resumeVersionLabel: '', notes: '',
}

const EMPLOYMENT_TYPES = ['FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERNSHIP']
const STATUSES = ['SAVED', 'APPLIED', 'ASSESSMENT', 'INTERVIEW', 'OFFER', 'REJECTED', 'WITHDRAWN']

export default function ApplicationForm() {
  const { id } = useParams()
  const navigate = useNavigate()
  const isEdit = Boolean(id)
  const [form, setForm] = useState(EMPTY)
  const [error, setError] = useState('')

  useEffect(() => {
    if (isEdit) {
      api.get(`/applications/${id}`).then(r => {
        const a = r.data
        setForm({
          companyName: a.companyName || '',
          jobTitle: a.jobTitle || '',
          jobUrl: a.jobUrl || '',
          location: a.location || '',
          employmentType: a.employmentType || 'FULL_TIME',
          status: a.status || 'SAVED',
          appliedDate: a.appliedDate || '',
          deadline: a.deadline ? a.deadline.slice(0, 16) : '',
          resumeVersionLabel: a.resumeVersionLabel || '',
          notes: a.notes || '',
        })
      })
    }
  }, [id])

  const set = (field, value) => setForm(f => ({ ...f, [field]: value }))

  const handleSubmit = async e => {
    e.preventDefault()
    setError('')
    const payload = {
      ...form,
      appliedDate: form.appliedDate || null,
      deadline: form.deadline ? form.deadline + ':00' : null,
    }
    try {
      if (isEdit) {
        await api.put(`/applications/${id}`, payload)
      } else {
        await api.post('/applications', payload)
      }
      navigate('/applications')
    } catch (err) {
      setError(err.response?.data?.error || 'Something went wrong.')
    }
  }

  const handleDelete = async () => {
    if (!window.confirm('Delete this application?')) return
    await api.delete(`/applications/${id}`)
    navigate('/applications')
  }

  const field = (label, key, type = 'text', opts = null) => (
    <div>
      <label className="block text-xs font-medium text-gray-600 mb-1">{label}</label>
      {opts
        ? <select className="w-full border rounded px-3 py-2 text-sm" value={form[key]}
            onChange={e => set(key, e.target.value)}>
            {opts.map(o => <option key={o}>{o}</option>)}
          </select>
        : <input className="w-full border rounded px-3 py-2 text-sm" type={type}
            value={form[key]} onChange={e => set(key, e.target.value)} />}
    </div>
  )

  return (
    <div className="min-h-screen bg-gray-50">
      <Navbar />
      <div className="max-w-2xl mx-auto p-6">
        <div className="flex justify-between items-center mb-6">
          <h2 className="text-xl font-bold text-gray-800">{isEdit ? 'Edit Application' : 'New Application'}</h2>
          {isEdit && (
            <button onClick={handleDelete} className="text-red-500 text-sm hover:underline">Delete</button>
          )}
        </div>

        {error && <p className="text-red-500 text-sm mb-4">{error}</p>}

        <form onSubmit={handleSubmit} className="bg-white rounded-xl shadow p-6 space-y-4">
          <div className="grid grid-cols-2 gap-4">
            {field('Company Name *', 'companyName')}
            {field('Job Title *', 'jobTitle')}
            {field('Job URL', 'jobUrl', 'url')}
            {field('Location', 'location')}
            {field('Employment Type *', 'employmentType', 'text', EMPLOYMENT_TYPES)}
            {field('Status *', 'status', 'text', STATUSES)}
            {field('Applied Date', 'appliedDate', 'date')}
            {field('Deadline', 'deadline', 'datetime-local')}
            {field('Resume Version', 'resumeVersionLabel')}
          </div>
          <div>
            <label className="block text-xs font-medium text-gray-600 mb-1">Notes</label>
            <textarea className="w-full border rounded px-3 py-2 text-sm" rows={3}
              value={form.notes} onChange={e => set('notes', e.target.value)} />
          </div>
          <div className="flex gap-3 pt-2">
            <button type="submit"
              className="bg-indigo-600 text-white px-5 py-2 rounded text-sm hover:bg-indigo-700">
              {isEdit ? 'Save Changes' : 'Create'}
            </button>
            <button type="button" onClick={() => navigate('/applications')}
              className="border px-5 py-2 rounded text-sm hover:bg-gray-50">
              Cancel
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}
