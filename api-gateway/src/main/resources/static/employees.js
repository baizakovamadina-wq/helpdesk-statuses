(() => {
    const $ = id => document.getElementById(id);

    const panel = $("employeeFormPanel");
    const form = $("employeeForm");
    const result = $("employeeResult");
    const credentials = $("employeeCredentials");
    const submit = $("createEmployeeBtn");

    let generation = 0;

    function reset() {
        generation++;
        form.reset();
        form.hidden = false;
        result.hidden = true;
        result.textContent = "";
        credentials.hidden = true;
        $("createdEmployeeEmail").value = "";
        $("createdEmployeePassword").value = "";
        submit.disabled = false;
        submit.textContent = "Create employee";
    }

    function close() {
        reset();
        panel.hidden = true;
    }

    $("openEmployeeForm").addEventListener("click", () => {
        reset();
        panel.hidden = false;
    });

    $("cancelEmployeeBtn").addEventListener("click", close);
    $("closeEmployeeCredentials").addEventListener("click", close);
    $("portalLogoutBtn").addEventListener("click", close);

    $("copyEmployeePassword").addEventListener("click", async () => {
        try {
            await navigator.clipboard.writeText(
                $("createdEmployeePassword").value
            );
        } catch {
            $("createdEmployeePassword").select();
        }
    });

    form.addEventListener("submit", async event => {
        event.preventDefault();

        const session = window.helpdeskSession;

        if (!session || !session.user.authorities.includes("ROLE_ADMIN")) {
            return;
        }

        const attempt = ++generation;

        submit.disabled = true;
        submit.textContent = "Creating...";
        result.hidden = true;

        try {
            const response = await fetch("/api/v1/employees", {
                method: "POST",
                cache: "no-store",
                headers: {
                    "Content-Type": "application/json",
                    "Authorization": "Bearer " + session.token,
                    "X-Correlation-Id": crypto.randomUUID()
                },
                body: JSON.stringify({
                    firstName: $("employeeFirstName").value.trim(),
                    lastName: $("employeeLastName").value.trim(),
                    email: $("employeeCorporateEmail").value.trim()
                })
            });

            const data = await response.json();

            if (attempt !== generation) return;

            if (response.status === 401) {
                window.helpdeskSession = null;
                location.reload();
                return;
            }

            if (!response.ok) {
                throw new Error(
                    data.message || "Could not create employee"
                );
            }

            form.reset();
            form.hidden = true;

            $("createdEmployeeEmail").value = data.email;
            $("createdEmployeePassword").value = data.temporaryPassword;

            credentials.hidden = false;

        } catch (error) {
            if (attempt !== generation) return;

            result.textContent = error.message;
            result.hidden = false;
        } finally {
            if (attempt === generation) {
                submit.disabled = false;
                submit.textContent = "Create employee";
            }
        }
    });

    new MutationObserver(() => {
        if ($("adminView").hidden) close();
    }).observe($("adminView"), {
        attributes: true,
        attributeFilter: ["hidden"]
    });
})();
