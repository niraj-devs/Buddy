import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ArrowRight, BookOpen, Eye, EyeOff } from 'lucide-react'
import './Login.css'
import PosterBackground from './PosterBackground'
import { register } from '../../services/authService'
import { isAuthenticated } from '../../services/authTokenService'

function Register() {
    const navigate = useNavigate()

    const [form, setForm] = useState({
        firstName: '',
        lastName: '',
        email: '',
        password: '',
        confirmPassword: '',
    })

    const [showPassword, setShowPassword] = useState(false)
    const [showConfirmPassword, setShowConfirmPassword] = useState(false)
    const [termsAccepted, setTermsAccepted] = useState(false)
    const [isSubmitting, setIsSubmitting] = useState(false)
    const [error, setError] = useState('')

    useEffect(() => {
        if (isAuthenticated()) {
            navigate('/dashboard', { replace: true })
        }
    }, [navigate])

    const handleChange = (event) => {
        const { name, value } = event.target

        setForm((previous) => ({
            ...previous,
            [name]: value,
        }))

        setError('')
    }

    const handleSubmit = async (event) => {
        event.preventDefault()

        if (!form.firstName.trim() || !form.lastName.trim()) {
            setError('Please enter your first and last name.')
            return
        }

        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
            setError('Please enter a valid email address.')
            return
        }

        if (form.password.length < 8) {
            setError('Your password must contain at least 8 characters.')
            return
        }

        if (form.password !== form.confirmPassword) {
            setError('Your passwords do not match.')
            return
        }

        if (!termsAccepted) {
            setError('Please accept the Terms of Service and Privacy Policy.')
            return
        }

        setIsSubmitting(true)
        setError('')

        try {
            const result = await register({
                firstName: form.firstName.trim(),
                lastName: form.lastName.trim(),
                email: form.email.trim(),
                password: form.password,
            })

            navigate('/login', {
                replace: true,
                state: {
                    registeredEmail: result.email,
                    registrationMessage:
                        result.message || 'Registration successful. Please sign in.',
                },
            })
        } catch (requestError) {
            setError(
                requestError.message ||
                'Could not create your account. Please try again.'
            )
        } finally {
            setIsSubmitting(false)
        }
    }

    return (
        <main className="buddy-login buddy-register-page">
            <PosterBackground />

            <section className="buddy-login-content">
                <Link to="/" className="auth-brand buddy-login-brand">
                    <span className="auth-brand-icon">
                        <BookOpen size={22} />
                    </span>
                    <span>Buddy</span>
                </Link>

                <div className="buddy-signin-card">
                    <div className="buddy-signin-heading">
                        <p className="buddy-signin-eyebrow">YOUR STUDENT SPACE</p>
                        <h1>Create your account</h1>
                        <p>Start your journey with Buddy. Learn, build, and grow together.</p>
                    </div>

                    <form className="buddy-signin-form" onSubmit={handleSubmit} noValidate>
                        <label className="buddy-floating-field">
                            <input id="register-firstName" name="firstName" type="text" placeholder=" " autoComplete="given-name" value={form.firstName} onChange={handleChange} required />
                            <span>First name</span>
                        </label>

                        <label className="buddy-floating-field">
                            <input id="register-lastName" name="lastName" type="text" placeholder=" " autoComplete="family-name" value={form.lastName} onChange={handleChange} required />
                            <span>Last name</span>
                        </label>

                        <label className="buddy-floating-field">
                            <input id="register-email" name="email" type="email" placeholder=" " autoComplete="email" value={form.email} onChange={handleChange} required />
                            <span>Email address</span>
                        </label>

                        <label className="buddy-floating-field buddy-password-field">
                            <input id="register-password" name="password" type={showPassword ? 'text' : 'password'} placeholder=" " autoComplete="new-password" value={form.password} onChange={handleChange} required />
                            <span>Password</span>
                            <button type="button" className="buddy-password-toggle" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? 'Hide password' : 'Show password'}>
                                {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                            </button>
                        </label>

                        <label className="buddy-floating-field buddy-password-field">
                            <input id="register-confirmPassword" name="confirmPassword" type={showConfirmPassword ? 'text' : 'password'} placeholder=" " autoComplete="new-password" value={form.confirmPassword} onChange={handleChange} required />
                            <span>Confirm password</span>
                            <button type="button" className="buddy-password-toggle" onClick={() => setShowConfirmPassword((value) => !value)} aria-label={showConfirmPassword ? 'Hide confirm password' : 'Show confirm password'}>
                                {showConfirmPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                            </button>
                        </label>

                        <label className="buddy-register-terms">
                            <input
                                id="register-terms"
                                type="checkbox"
                                checked={termsAccepted}
                                onChange={(event) => {
                                    setTermsAccepted(event.target.checked)
                                    setError('')
                                }}
                            />
                            <span>
                                I agree to the <Link to="/terms">Terms of Service</Link>
                                {' '}and <Link to="/privacy">Privacy Policy</Link>
                            </span>
                        </label>

                        {error && <p className="buddy-register-error" role="alert">{error}</p>}

                        <button type="submit" className="buddy-signin-submit" disabled={isSubmitting}>
                            {isSubmitting ? 'Creating account...' : 'Create account'}
                            {!isSubmitting && <ArrowRight size={18} />}
                        </button>
                    </form>

                    <p className="buddy-signup-prompt">
                        Already have an account? <Link to="/login">Sign in</Link>
                    </p>

                    <p className="buddy-signin-disclaimer">
                        Your pace. Your priorities. Your progress.
                    </p>
                </div>
            </section>
        </main>
    )
}

export default Register