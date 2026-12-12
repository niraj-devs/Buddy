import { ShieldCheck } from 'lucide-react'
import './AdminFooter.css'

function AdminFooter() {
    return (
        <footer className="admin-footer">
            <div className="admin-footer-brand">
                <strong>Buddy</strong>
                <span>Administration Portal</span>
            </div>
            <div className="admin-footer-security">
                <ShieldCheck size={15} />
                <span>Authorized administration workspace</span>
            </div>
            <p>© {new Date().getFullYear()} Buddy. All rights reserved.</p>
        </footer>
    )
}

export default AdminFooter