import { NavLink } from 'react-router-dom'
import {
    LayoutDashboard, GraduationCap, BriefcaseBusiness,
    Users, FolderKanban, ChartNoAxesCombined, Settings,
    ShieldCheck, X, BookOpen, Network, ClipboardCheck
} from 'lucide-react'
import './AdminSidebar.css'

const groups = [
    {
        label: 'OVERVIEW',
        items: [
            { to: '/admin/dashboard', label: 'Dashboard', icon: LayoutDashboard },
        ],
    },
    {
        label: 'ACADEMIC MANAGEMENT',
        items: [
            { to: '/admin/academics', label: 'Academic Management', icon: GraduationCap },
        ],
    },
    {
        label: 'CAREER MANAGEMENT',
        items: [
            { to: '/admin/roadmaps', label: 'Career Roadmaps', icon: Network },
            { to: '/admin/skills', label: 'Skill Library', icon: BookOpen },
            { to: '/admin/evidence', label: 'Evidence Reviews', icon: ClipboardCheck },
            { to: '/admin/opportunities', label: 'Opportunities', icon: BriefcaseBusiness },
        ],
    },
    {
        label: 'PLATFORM MANAGEMENT',
        items: [
            { to: '/admin/students', label: 'Students', icon: Users },
            { to: '/admin/projects', label: 'Projects', icon: FolderKanban },
            { to: '/admin/reports', label: 'Reports', icon: ChartNoAxesCombined },
            { to: '/admin/settings', label: 'Settings', icon: Settings },
        ],
    },
]

function AdminSidebar({ open, onClose }) {
    return (
        <>
            {open && (
                <button
                    type="button"
                    className="admin-sidebar-backdrop"
                    onClick={onClose}
                    aria-label="Close navigation"
                />
            )}

            <aside className={`admin-sidebar ${open ? 'is-open' : ''}`}>
                <div className="admin-sidebar-brand">
                    <div className="admin-brand-mark">B</div>
                    <div className="admin-brand-copy">
                        <strong>Buddy</strong>
                        <span>Administration</span>
                    </div>
                    <button
                        type="button"
                        className="admin-sidebar-close"
                        onClick={onClose}
                        aria-label="Close navigation"
                    >
                        <X size={19} />
                    </button>
                </div>

                <nav className="admin-sidebar-nav" aria-label="Admin navigation">
                    {groups.map((group) => (
                        <div className="admin-nav-group" key={group.label}>
                            <div className="admin-sidebar-section">{group.label}</div>
                            {group.items.map(({ to, label, icon: Icon }) => (
                                <NavLink
                                    key={to}
                                    to={to}
                                    end
                                    onClick={onClose}
                                    className={({ isActive }) =>
                                        `admin-sidebar-link ${isActive ? 'active' : ''}`
                                    }
                                >
                                    <Icon size={18} />
                                    <span>{label}</span>
                                </NavLink>
                            ))}
                        </div>
                    ))}
                </nav>

                <div className="admin-sidebar-footer">
                    <ShieldCheck size={17} />
                    <span>Secure admin access</span>
                </div>
            </aside>
        </>
    )
}

export default AdminSidebar