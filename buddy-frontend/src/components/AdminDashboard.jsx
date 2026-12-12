import { Link } from 'react-router-dom'
import { GraduationCap, ArrowUpRight, ShieldCheck } from 'lucide-react'
import './AdminDashboard.css'

function AdminDashboard() {
    const adminName =
        localStorage.getItem('buddyFirstName') ||
        sessionStorage.getItem('buddyFirstName') ||
        'Administrator'

    return (
        <section className="admin-dashboard">
            <div className="admin-dashboard-heading">
                <span className="admin-eyebrow">BUDDY ADMINISTRATION</span>
                <h1>Welcome, {adminName}</h1>
                <p>Manage Buddy platform content and administrative operations.</p>
            </div>

            <div className="admin-dashboard-banner">
                <div className="admin-banner-icon">
                    <ShieldCheck size={25} />
                </div>
                <div>
                    <strong>Administrator workspace</strong>
                    <p>
                        This workspace is separate from the student experience.
                        Manage platform-level resources from here.
                    </p>
                </div>
            </div>

            <div className="admin-dashboard-section-heading">
                <div>
                    <h2>Workspace modules</h2>
                    <p>Administrative tools available to you.</p>
                </div>
            </div>

            <div className="admin-module-grid">
                <Link to="/admin/academics" className="admin-module-card">
                    <div className="admin-module-icon">
                        <GraduationCap size={23} />
                    </div>
                    <div className="admin-module-copy">
                        <h3>Academic Management</h3>
                        <p>
                            Manage colleges, branches, semesters, subjects,
                            sections, units, topics and learning content.
                        </p>
                    </div>
                    <ArrowUpRight size={19} className="admin-module-arrow" />
                </Link>
            </div>
        </section>
    )
}

export default AdminDashboard