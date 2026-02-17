// API BASE URL
const API_BASE_URL = 'http://localhost:8080/api';

// Get stored token from localStorage
function getToken() {
    return localStorage.getItem('authToken');
}

// Save token to localStorage
function saveToken(token) {
    localStorage.setItem('authToken', token);
}

// Remove token from localStorage
function removeToken() {
    localStorage.removeItem('authToken');
}

// Check if user is logged in on page load
function checkLoginStatus() {
    const token = getToken();
    if (token) {
        verifyToken(token);
    }
}

// Toggle between login and register forms
function toggleForms(event) {
    event.preventDefault();
    const loginForm = document.getElementById('loginForm');
    const registerForm = document.getElementById('registerForm');
    
    loginForm.style.display = loginForm.style.display === 'none' ? 'block' : 'none';
    registerForm.style.display = registerForm.style.display === 'none' ? 'block' : 'none';
    
    // Clear error messages
    clearErrorMessage('loginError');
    clearErrorMessage('registerError');
}

// Clear error message
function clearErrorMessage(elementId) {
    const errorElement = document.getElementById(elementId);
    errorElement.textContent = '';
    errorElement.classList.remove('show');
}

// Show error message
function showErrorMessage(elementId, message) {
    const errorElement = document.getElementById(elementId);
    errorElement.textContent = message;
    errorElement.classList.add('show');
}

// Handle login form submission
async function handleLogin(event) {
    event.preventDefault();
    
    const username = document.getElementById('loginUsername').value;
    const password = document.getElementById('loginPassword').value;
    
    clearErrorMessage('loginError');
    
    try {
        const response = await fetch(`${API_BASE_URL}/auth/login`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                username: username,
                password: password
            })
        });
        
        const data = await response.json();
        
        if (response.ok && data.success) {
            // Save token and show dashboard
            saveToken(data.token);
            showDashboard(data.user);
        } else {
            showErrorMessage('loginError', data.message || 'Login failed');
        }
    } catch (error) {
        showErrorMessage('loginError', 'Connection error: ' + error.message);
    }
}

// Handle register form submission
async function handleRegister(event) {
    event.preventDefault();
    
    const username = document.getElementById('registerUsername').value;
    const email = document.getElementById('registerEmail').value;
    const password = document.getElementById('registerPassword').value;
    const confirmPassword = document.getElementById('confirmPassword').value;
    
    clearErrorMessage('registerError');
    
    try {
        const response = await fetch(`${API_BASE_URL}/auth/register`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                username: username,
                email: email,
                password: password,
                confirmPassword: confirmPassword
            })
        });
        
        const data = await response.json();
        
        if (response.ok && data.success) {
            // Clear form and show success message
            event.target.reset();
            showSuccessMessage('registerError', data.message + ' You can now login.');
            
            // Switch to login form after 2 seconds
            setTimeout(() => {
                toggleForms(event);
            }, 2000);
        } else {
            showErrorMessage('registerError', data.message || 'Registration failed');
        }
    } catch (error) {
        showErrorMessage('registerError', 'Connection error: ' + error.message);
    }
}

// Show success message
function showSuccessMessage(elementId, message) {
    const errorElement = document.getElementById(elementId);
    errorElement.textContent = message;
    errorElement.className = 'success-message';
}

// Verify token with backend
async function verifyToken(token) {
    try {
        const response = await fetch(`${API_BASE_URL}/auth/verify`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            }
        });
        
        const data = await response.json();
        
        if (response.ok && data.success) {
            showDashboard(data.user);
        } else {
            removeToken();
            showAuthForms();
        }
    } catch (error) {
        console.error('Token verification failed:', error);
        removeToken();
        showAuthForms();
    }
}

// Show dashboard
function showDashboard(user) {
    const authContainer = document.getElementById('authContainer');
    const dashboardContainer = document.getElementById('dashboardContainer');
    
    authContainer.style.display = 'none';
    dashboardContainer.style.display = 'block';
    
    // Display user profile
    const profileInfo = document.getElementById('profileInfo');
    profileInfo.innerHTML = `
        <p><strong>Username:</strong> ${user.username}</p>
        <p><strong>Email:</strong> ${user.email}</p>
        <p><strong>Account Created:</strong> ${new Date(user.createdAt).toLocaleString()}</p>
    `;
    
    // Fetch protected content
    fetchDashboardMessage();
    
    // Display token
    const token = getToken();
    document.getElementById('tokenDisplay').textContent = token;
}

// Fetch dashboard message from protected route
async function fetchDashboardMessage() {
    const token = getToken();
    
    try {
        const response = await fetch(`${API_BASE_URL}/dashboard`, {
            method: 'GET',
            headers: {
                'Authorization': `Bearer ${token}`
            }
        });
        
        const data = await response.json();
        
        if (response.ok) {
            document.getElementById('dashboardMessage').textContent = data.message;
        } else {
            document.getElementById('dashboardMessage').textContent = 'Failed to load dashboard content';
        }
    } catch (error) {
        document.getElementById('dashboardMessage').textContent = 'Error: ' + error.message;
    }
}

// Show auth forms
function showAuthForms() {
    const authContainer = document.getElementById('authContainer');
    const dashboardContainer = document.getElementById('dashboardContainer');
    
    authContainer.style.display = 'block';
    dashboardContainer.style.display = 'none';
    
    // Reset forms
    document.getElementById('loginForm').reset();
    document.getElementById('registerForm').reset();
    clearErrorMessage('loginError');
    clearErrorMessage('registerError');
}

// Handle logout
function handleLogout() {
    removeToken();
    showAuthForms();
}

// Initialize on page load
document.addEventListener('DOMContentLoaded', function() {
    checkLoginStatus();
});
