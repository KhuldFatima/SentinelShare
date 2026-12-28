export type User = { username: string; role: 'SENDER' | 'ADMIN' }

async function post(path: string, data?: FormData): Promise<Response> {
  return fetch('/api/auth/' + path, {
    method: 'POST',
    // URL-encoded fields; the session cookie is sent automatically
    body: data ? new URLSearchParams(data as unknown as Record<string, string>) : undefined,
  })
}

export async function currentUser(): Promise<User | null> {
  const res = await fetch('/api/auth/me')
  if (res.status === 401) return null
  if (!res.ok) throw new Error('Server unavailable')
  return res.json()
}

export async function login(data: FormData): Promise<User> {
  const res = await post('login', data)
  if (res.status === 401) throw new Error('Wrong username or password.')
  if (!res.ok) throw new Error('Login failed. Check that Spring Boot is running.')
  return res.json()
}

export async function register(data: FormData): Promise<void> {
  const res = await post('register', data)
  if (res.status === 409) throw new Error('That username is not available.')
  if (res.status === 400) throw new Error('Username: 3-30 letters, digits or _. Password: at least 8 characters.')
  if (!res.ok) throw new Error('Registration failed. Check that Spring Boot is running.')
}

export async function logout(): Promise<void> {
  const res = await post('logout')
  if (!res.ok) throw new Error('Logout failed. Try again.')
}
