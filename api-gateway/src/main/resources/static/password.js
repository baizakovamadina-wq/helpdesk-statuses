(() => {
    const $ = id => document.getElementById(id);

    const overlay = $("passwordOverlay");
    const form = $("changePasswordForm");
    const errorBox = $("passwordError");
    const submit = $("savePasswordBtn");

    let required = false;

    function openPasswordForm(mandatory) {
        required = mandatory;

        form.reset();
        errorBox.hidden = true;

        $("passwordHeading").textContent = mandatory
            ? "Change your temporary password"
            : "Change password";

        $("passwordInstruction").textContent = mandatory
            ? "You must change your password before using HelpDesk."
            : "Enter your current password and choose a new one.";

        $("cancelPasswordBtn").hidden = mandatory;

        overlay.hidden = false;
        $("portal").inert = true;
        $("currentPassword").focus();
    }

    window.openHelpdeskPasswordForm = () => {
        const session = window.helpdeskSession;

        if (session && session.user.passwordChangeAvailable) {
            openPasswordForm(session.user.mustChangePassword);
        }
    };

    document.addEventListener("helpdesk:authenticated", () => {
        const session = window.helpdeskSession;

        if (session && session.user.mustChangePassword) {
            openPasswordForm(true);
        }
    });

    window.addEventListener("helpdesk:authenticated", () => {
        const session = window.helpdeskSession;

        if (session && session.user.mustChangePassword) {
            openPasswordForm(true);
        }
    });

    $("cancelPasswordBtn").addEventListener("click", () => {
        if (!required) {
            form.reset();
            overlay.hidden = true;
            $("portal").inert = false;
        }
    });

    $("passwordLogoutBtn").addEventListener("click", () => {
        form.reset();
        window.helpdeskSession = null;
        location.reload();
    });

    form.addEventListener("submit", async event => {
        event.preventDefault();

        const session = window.helpdeskSession;
        if (!session) return;

        const current = $("currentPassword").value;
        const next = $("newPassword").value;
        const confirm = $("confirmPassword").value;

        errorBox.hidden = true;

        function showError(message) {
            errorBox.textContent = message;
            errorBox.hidden = false;
        }

        if (next !== confirm) {
            showError("Passwords do not match.");
            return;
        }

        if (next === current) {
            showError("Choose a different password.");
            return;
        }

        if (next.length < 12 ||
            new TextEncoder().encode(next).length > 72) {
            showError("Password must contain at least 12 characters and no more than 72 bytes.");
            return;
        }

        submit.disabled = true;
        submit.textContent = "Changing password...";

        try {
            const response = await fetch(
                "/api/v1/auth/change-password",
                {
                    method: "POST",
                    cache: "no-store",
                    headers: {
                        "Content-Type": "application/json",
                        "Authorization": "Bearer " + session.token,
                        "X-Correlation-Id": crypto.randomUUID()
                    },
                    body: JSON.stringify({
                        currentPassword: current,
                        newPassword: next
                    })
                }
            );

            if (response.status === 401) {
                window.helpdeskSession = null;
                location.reload();
                return;
            }

            if (!response.ok) {
                const data = await response.json().catch(() => ({}));

                throw new Error(
                    data.message || "Could not change password."
                );
            }

            form.reset();
            window.helpdeskSession = null;

            alert("Password changed successfully. Please log in again.");

            location.reload();

        } catch (error) {
            showError(error.message);
        } finally {
            submit.disabled = false;
            submit.textContent = "Change password";
        }
    });
})();
