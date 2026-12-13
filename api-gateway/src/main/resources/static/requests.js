(() => {
    const $ = id => document.getElementById(id);

    const form = $("requestForm");
    const result = $("requestResult");
    const submit = $("submitRequestBtn");

    let pendingKey = null;

    const observer = new MutationObserver(() => {
        if (!$("requestView").hidden && window.helpdeskSession) {
            $("requestEmployee").value =
                window.helpdeskSession.user.username;

            $("requestType").value =
                $("requestTitle").textContent;

            $("requestSummary").value = "";
            $("requestCategory").value =
                $("requestView").dataset.category || "";
            $("requestDescription").value = "";
            $("requestPriority").value = "MEDIUM";
            submit.textContent = "Submit request";
            result.hidden = true;
            submit.disabled = false;
            pendingKey = null;
        }
    });

    observer.observe($("requestView"), {
        attributes: true,
        attributeFilter: ["hidden"]
    });

    form.addEventListener("submit", async event => {
        event.preventDefault();

        const session = window.helpdeskSession;

        if (!session || Date.now() >= session.expiresAt) {
            window.location.reload();
            return;
        }

        submit.disabled = true;
        submit.textContent = "Submitting...";
        result.hidden = true;

        const businessKey = pendingKey ||
            "HD-" + crypto.randomUUID().toUpperCase();

        pendingKey = businessKey;

        try {
            const response = await fetch("/api/v1/tickets", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                    "Authorization": "Bearer " + session.token,
                    "X-Correlation-Id": crypto.randomUUID()
                },
                body: JSON.stringify({
                    businessKey: businessKey,
                    title: $("requestSummary").value.trim(),
                    category: $("requestCategory").value,
                    requestType: $("requestType").value,
                    description: $("requestDescription").value.trim(),
                    priority: $("requestPriority").value
                })
            });

            const data = await response.json();

            if (response.status === 401) {
                window.helpdeskSession = null;
                window.location.reload();
                return;
            }

            if (!response.ok) {
                throw new Error(
                    (data.message || "Unable to create request") +
                    "\nHTTP: " + response.status +
                    "\nCorrelation ID: " +
                    (data.correlationId || "Not available")
                );
            }

            result.className = "request-success";
            result.textContent =
                "Your request has been submitted successfully!\n" +
                "Request number: " + data.businessKey + "\n" +
                "Ticket ID: " + data.id + "\n" +
                "Status: " + data.status + "\n" +
                "Priority: " + data.priority + "\n" +
                "HTTP: " + response.status;

            result.hidden = false;
            submit.textContent = "Submitted";

        } catch (error) {
            result.className = "request-error";
            result.textContent = error.message;
            result.hidden = false;
            submit.disabled = false;
            submit.textContent = "Submit request";
        }
    });
})();
