// =====================================================================
//  Login and Register pages (plain JavaScript)
// =====================================================================

function showFormError(message) {
    const box = document.getElementById("form-error");
    box.textContent = message;
    box.hidden = false;
}

// Sends the email and password to Spring Security (POST /login).
// Spring Security creates a session cookie when the login is correct.
async function login(email, password) {
    const response = await fetch("/login", {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body: new URLSearchParams({ username: email.trim().toLowerCase(), password: password })
    });
    if (!response.ok) {
        throw new Error("Invalid email or password");
    }
}

// If the user is already logged in, go straight to the app
fetch("/auth/me").then(function (response) {
    if (response.ok) {
        window.location.href = "index.html";
    }
});

// ----- Login page -----
const loginForm = document.getElementById("login-form");
if (loginForm) {
    loginForm.addEventListener("submit", async function (event) {
        event.preventDefault();
        const email = document.getElementById("login-email").value;
        const password = document.getElementById("login-password").value;

        if (email.trim() === "" || password === "") {
            showFormError("Enter your email and password.");
            return;
        }
        try {
            await login(email, password);
            window.location.href = "index.html";
        } catch (e) {
            showFormError(e.message);
        }
    });
}

// ----- Register page -----
const registerForm = document.getElementById("register-form");
if (registerForm) {
    registerForm.addEventListener("submit", async function (event) {
        event.preventDefault();

        const account = {
            name: document.getElementById("reg-name").value,
            phone: document.getElementById("reg-phone").value,
            email: document.getElementById("reg-email").value,
            password: document.getElementById("reg-password").value
        };

        try {
            const response = await fetch("/auth/register", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(account)
            });

            if (!response.ok) {
                let message = "Could not create the account.";
                try {
                    const data = await response.json();
                    if (data.validationErrors) {
                        message = Object.values(data.validationErrors).join(". ");
                    } else if (data.message) {
                        message = data.message;
                    }
                } catch (e) { /* keep the default message */ }
                throw new Error(message);
            }

            // Account created: log in automatically
            await login(account.email, account.password);
            window.location.href = "index.html";
        } catch (e) {
            showFormError(e.message);
        }
    });
}
