import { ShieldCheck, ArrowLeft } from 'lucide-react'
import { Link } from 'react-router-dom'
import './AdminModulePlaceholder.css'

function AdminModulePlaceholder({ title, description }) {
    return (
        <section className="admin-placeholder">
            <div className="admin-placeholder-icon">
                <ShieldCheck size={26} />
            </div>
            <span className="admin-placeholder-eyebrow">ADMINISTRATION MODULE</span>
            <h1>{title}</h1>
            <p>{description}</p>
            <div className="admin-placeholder-status">
                <span />
                This module is planned and not yet available.
            </div>
            <Link to="/admin/dashboard" className="admin-placeholder-back">
                <ArrowLeft size={16} />
                Back to dashboard
            </Link>
        </section>
    )
}

export default AdminModulePlaceholder