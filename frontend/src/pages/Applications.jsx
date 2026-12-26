import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import api from '../api'
import Navbar from '../components/Navbar'

const STATUSES = ['', 'SAVED', 'APPLIED', 'ASSESSMENT', 'INTERVIEW', 'OFFER', 'REJECTED', 'WITHDRAWN']

const STATUS_COLORS = {
  SAVED: 'bg-gray-100 text-gray-600',
  APPLIED: 'bg-blue-100 text-blue-700',
  ASSESSMENT: 'bg-yellow-100 text-yellow-700',
  INTERVIEW: 'bg-purple-100 text-purple-700',
  OFFER: 'bg-green-100 text-green-700',
  REJECTED: 'bg-red-100 text-red-700',
  WITHDRAWN: 'bg-orange-100 text-orange-700',
}

export default function Applications() {
  const navigate = useNavigate()
  const [data, setData] = useState({ content: [], totalPages: 0 })
  const [status, setStatus] = useState('')
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)

  useEffect(() => {
    const params = new URLSearchParams({ page, size: 10, sort: 'deadline,asc' })
    if (status) params.set('status', status)
    if (search) params.set('search', search)
    api.get(`/applications?${params}`).then(r => setData(r.data))
  }, [status, search, page])

  return (
    <div className="min-h-screen bg-gray-50">
      <Navbar />
      <div className="max-w-5xl mx-auto p-6">
        <div className="flex justify-between items-center mb-4">
          <h2 className="text-xl font-bold text-gray-800">Applications</h2>
          <div className="flex gap-2">
            <a href="/api/v1/applications/export.csv"
              className="border border-gray-300 text-gray-600 px-4 py-2 rounded text-sm hover:bg-gray-50">
              ↓ Export CSV
            </a>
            <button onClick={() => navigate('/applications/new')}
              className="bg-indigo-600 text-white px-4 py-2 rounded text-sm hover:bg-indigo-700">
              + New
            </button>
          </div>
        </div>

        {/* Filters */}
        <div className="flex gap-3 mb-4">
          <input className="border rounded px-3 py-2 text-sm flex-1" placeholder="Search company..."
            value={search} onChange={e => { setSearch(e.target.value); setPage(0) }} />
          <select className="border rounded px-3 py-2 text-sm"
            value={status} onChange={e => { setStatus(e.target.value); setPage(0) }}>
            {STATUSES.map(s => <option key={s} value={s}>{s || 'All statuses'}</option>)}
          </select>
        </div>

        {/* Table */}
        <div className="bg-white rounded-xl shadow overflow-hidden">
          <table className="w-full text-sm">
            <thead className="bg-gray-50 text-gray-500 text-xs uppercase">
              <tr>
                <th className="px-4 py-3 text-left">Company</th>
                <th className="px-4 py-3 text-left">Role</th>
                <th className="px-4 py-3 text-left">Status</th>
                <th className="px-4 py-3 text-left">Applied</th>
                <th className="px-4 py-3 text-left">Deadline</th>
              </tr>
            </thead>
            <tbody className="divide-y">
              {data.content.length === 0
                ? <tr><td colSpan={5} className="text-center py-8 text-gray-400">No applications found.</td></tr>
                : data.content.map(a => (
                  <tr key={a.id} className="hover:bg-gray-50 cursor-pointer"
                    onClick={() => navigate(`/applications/${a.id}`)}>
                    <td className="px-4 py-3 font-medium">{a.companyName}</td>
                    <td className="px-4 py-3 text-gray-600">{a.jobTitle}</td>
                    <td className="px-4 py-3">
                      <span className={`px-2 py-1 rounded-full text-xs font-medium ${STATUS_COLORS[a.status]}`}>
                        {a.status}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-gray-500">{a.appliedDate || '—'}</td>
                    <td className="px-4 py-3 text-gray-500">
                      {a.deadline ? new Date(a.deadline).toLocaleDateString() : '—'}
                    </td>
                  </tr>
                ))}
            </tbody>
          </table>
        </div>

        {/* Pagination */}
        {data.totalPages > 1 && (
          <div className="flex justify-center gap-2 mt-4">
            {Array.from({ length: data.totalPages }, (_, i) => (
              <button key={i} onClick={() => setPage(i)}
                className={`px-3 py-1 rounded text-sm ${i === page ? 'bg-indigo-600 text-white' : 'bg-white border'}`}>
                {i + 1}
              </button>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}
