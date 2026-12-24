import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import api from '../api'
import Navbar from '../components/Navbar'

const STATUS_COLORS = {
  SAVED: 'bg-gray-100 text-gray-700',
  APPLIED: 'bg-blue-100 text-blue-700',
  ASSESSMENT: 'bg-yellow-100 text-yellow-700',
  INTERVIEW: 'bg-purple-100 text-purple-700',
  OFFER: 'bg-green-100 text-green-700',
  REJECTED: 'bg-red-100 text-red-700',
  WITHDRAWN: 'bg-orange-100 text-orange-700',
}

export default function Dashboard() {
  const [apps, setApps] = useState([])
  const navigate = useNavigate()

  useEffect(() => {
    api.get('/applications?size=100').then(r => setApps(r.data.content))
  }, [])

  const counts = apps.reduce((acc, a) => {
    acc[a.status] = (acc[a.status] || 0) + 1
    return acc
  }, {})

  const upcoming = apps
    .filter(a => a.deadline && new Date(a.deadline) > new Date())
    .sort((a, b) => new Date(a.deadline) - new Date(b.deadline))
    .slice(0, 5)

  return (
    <div className="min-h-screen bg-gray-50">
      <Navbar />
      <div className="max-w-4xl mx-auto p-6">
        <div className="flex justify-between items-center mb-6">
          <h2 className="text-xl font-bold text-gray-800">Dashboard</h2>
          <button onClick={() => navigate('/applications/new')}
            className="bg-indigo-600 text-white px-4 py-2 rounded text-sm hover:bg-indigo-700">
            + New Application
          </button>
        </div>

        {/* Status counts */}
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 mb-8">
          {Object.entries(STATUS_COLORS).map(([status, cls]) => (
            <div key={status} className={`rounded-lg p-4 ${cls}`}>
              <div className="text-2xl font-bold">{counts[status] || 0}</div>
              <div className="text-xs font-medium mt-1">{status}</div>
            </div>
          ))}
        </div>

        {/* Upcoming deadlines */}
        <h3 className="font-semibold text-gray-700 mb-3">Upcoming Deadlines</h3>
        {upcoming.length === 0
          ? <p className="text-sm text-gray-400">No upcoming deadlines.</p>
          : (
            <div className="bg-white rounded-xl shadow divide-y">
              {upcoming.map(a => (
                <div key={a.id} className="flex justify-between items-center px-4 py-3 hover:bg-gray-50 cursor-pointer"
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
