import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import api from '../api'
import Navbar from '../components/Navbar'

const STATUS_COLORS = {
  SAVED:       'bg-gray-100 text-gray-700',
  APPLIED:     'bg-blue-100 text-blue-700',
  ASSESSMENT:  'bg-yellow-100 text-yellow-700',
  INTERVIEW:   'bg-purple-100 text-purple-700',
  OFFER:       'bg-green-100 text-green-700',
  REJECTED:    'bg-red-100 text-red-700',
  WITHDRAWN:   'bg-orange-100 text-orange-700',
}

const BAR_COLORS = {
  SAVED:       'bg-gray-400',
  APPLIED:     'bg-blue-400',
  ASSESSMENT:  'bg-yellow-400',
  INTERVIEW:   'bg-purple-400',
  OFFER:       'bg-green-400',
  REJECTED:    'bg-red-400',
  WITHDRAWN:   'bg-orange-400',
}

export default function Dashboard() {
  const [stats, setStats] = useState(null)
  const [upcoming, setUpcoming] = useState([])
  const navigate = useNavigate()

  useEffect(() => {
    api.get('/stats').then(r => setStats(r.data))
    api.get('/applications?size=100').then(r => {
      const due = r.data.content
        .filter(a => a.deadline && new Date(a.deadline) > new Date())
        .sort((a, b) => new Date(a.deadline) - new Date(b.deadline))
        .slice(0, 5)
      setUpcoming(due)
    })
  }, [])

  const maxMonthCount = stats
    ? Math.max(1, ...stats.byMonth.map(m => m.count))
    : 1

  return (
    <div className="min-h-screen bg-gray-50">
      <Navbar />
      <div className="max-w-4xl mx-auto p-6">

        {/* Header */}
        <div className="flex justify-between items-center mb-6">
          <h2 className="text-xl font-bold text-gray-800">
            Dashboard {stats && <span className="text-gray-400 font-normal text-base">— {stats.total} total</span>}
          </h2>
          <button onClick={() => navigate('/applications/new')}
            className="bg-indigo-600 text-white px-4 py-2 rounded text-sm hover:bg-indigo-700">
            + New Application
          </button>
        </div>

        {/* Status cards */}
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 mb-8">
          {Object.entries(STATUS_COLORS).map(([status, cls]) => (
            <div key={status} className={`rounded-lg p-4 ${cls} cursor-pointer hover:opacity-80`}
              onClick={() => navigate(`/applications?status=${status}`)}>
              <div className="text-2xl font-bold">{stats?.byStatus[status] ?? 0}</div>
              <div className="text-xs font-medium mt-1">{status}</div>
            </div>
          ))}
        </div>

        {/* Monthly bar chart */}
        {stats?.byMonth?.length > 0 && (
          <div className="bg-white rounded-xl shadow p-5 mb-8">
            <h3 className="font-semibold text-gray-700 mb-4">Applications per Month</h3>
            <div className="flex items-end gap-3 h-32">
              {stats.byMonth.map(({ month, count }) => (
                <div key={month} className="flex flex-col items-center flex-1 gap-1">
                  <span className="text-xs text-gray-500">{count}</span>
                  <div
                    className="w-full bg-indigo-400 rounded-t transition-all"
                    style={{ height: `${(count / maxMonthCount) * 100}%`, minHeight: '4px' }}
                  />
                  <span className="text-xs text-gray-400">{month.slice(5)}</span>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* Status breakdown bar */}
        {stats && stats.total > 0 && (
          <div className="bg-white rounded-xl shadow p-5 mb-8">
            <h3 className="font-semibold text-gray-700 mb-3">Status Breakdown</h3>
            <div className="flex rounded-full overflow-hidden h-4">
              {Object.entries(stats.byStatus)
                .filter(([, count]) => count > 0)
                .map(([status, count]) => (
                  <div
                    key={status}
                    title={`${status}: ${count}`}
                    className={`${BAR_COLORS[status]} transition-all`}
                    style={{ width: `${(count / stats.total) * 100}%` }}
                  />
                ))}
            </div>
            <div className="flex flex-wrap gap-3 mt-3">
              {Object.entries(stats.byStatus)
                .filter(([, count]) => count > 0)
                .map(([status, count]) => (
                  <span key={status} className="flex items-center gap-1 text-xs text-gray-600">
                    <span className={`inline-block w-2 h-2 rounded-full ${BAR_COLORS[status]}`} />
                    {status} ({count})
                  </span>
                ))}
            </div>
          </div>
        )}

        {/* Upcoming deadlines */}
        <h3 className="font-semibold text-gray-700 mb-3">Upcoming Deadlines</h3>
        {upcoming.length === 0
          ? <p className="text-sm text-gray-400">No upcoming deadlines.</p>
          : (
            <div className="bg-white rounded-xl shadow divide-y">
              {upcoming.map(a => (
                <div key={a.id}
                  className="flex justify-between items-center px-4 py-3 hover:bg-gray-50 cursor-pointer"
                  onClick={() => navigate(`/applications/${a.id}`)}>
                  <div>
                    <p className="font-medium text-sm">{a.companyName}</p>
                    <p className="text-xs text-gray-500">{a.jobTitle}</p>
                  </div>
                  <div className="text-right">
                    <span className={`text-xs px-2 py-1 rounded-full ${STATUS_COLORS[a.status]}`}>{a.status}</span>
                    <p className="text-xs text-gray-400 mt-1">{new Date(a.deadline).toLocaleDateString()}</p>
                  </div>
                </div>
              ))}
            </div>
          )}

        <button onClick={() => navigate('/applications')}
          className="mt-6 text-indigo-600 text-sm hover:underline">
          View all applications →
        </button>
      </div>
    </div>
  )
}
