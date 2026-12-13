const email = document.getElementById("email");
const password = document.getElementById("password");
const form = document.getElementById("loginForm");
const error = document.getElementById("errorMessage");
const submit = document.getElementById("submitButton");
const toggle = document.getElementById("togglePassword");

toggle.addEventListener("click", () => {
    const visible = password.type === "text";
    password.type = visible ? "password" : "text";
    toggle.textContent = visible ? "Show" : "Hide";
});

form.addEventListener("submit", async event => {
    event.preventDefault();
    error.hidden = true;
    submit.disabled = true;
    submit.textContent = "Signing in...";

    try {
        const response = await fetch("/api/v1/auth/login", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "X-Correlation-Id": crypto.randomUUID()
            },
            body: JSON.stringify({
                username: email.value.trim(),
                password: password.value
            })
        });

        const data = await response.json();

        if (!response.ok) {
            throw new Error(
                response.status === 401
                    ? "Invalid email or password."
                    : "Unable to sign in. HTTP " + response.status
            );
        }

        const identity = await fetch("/api/me", {
            headers: {
                "Authorization": "Bearer " + data.accessToken
            }
        });

        if (!identity.ok) {
            throw new Error("Unable to verify your account.");
        }

        const user = await identity.json();

        window.helpdeskSession = {
            token: data.accessToken,
            user: user,
            expiresAt: Date.now() + data.expiresIn * 1000
        };

        document.dispatchEvent(
            new Event("helpdesk:authenticated")
        );

        submit.textContent = "Signed in";
        password.value = "";

    } catch (e) {
        error.textContent = e.message;
        error.hidden = false;
        submit.textContent = "Log in";
    } finally {
        submit.disabled = false;
    }
});
