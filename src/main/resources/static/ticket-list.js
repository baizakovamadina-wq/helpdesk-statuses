(() => {
    const $ = id => document.getElementById(id);

    const state = {
        requests: [],
        admin: []
    };

    function element(tag, text, className) {
        const node = document.createElement(tag);
        node.textContent = text ?? "";
        if (className) node.className = className;
        return node;
    }

    function formatDate(value) {
        if (!value) return "-";
        return new Date(value).toLocaleString("en-GB");
    }

    function renderStats(view) {
        const tickets = state[view];

        const stats = [
            ["Total requests", tickets.length],
            ["Open", tickets.filter(t => t.status === "OPEN").length],
            ["In progress", tickets.filter(t => t.status === "IN_PROGRESS").length],
            ["Resolved", tickets.filter(t => t.status === "RESOLVED").length]
        ];

        const container = $(view + "Stats");
        container.replaceChildren();

        stats.forEach(([label, value]) => {
            const card = element("div", "", "stat-card");
            card.append(
                element("div", label, "stat-label"),
                element("div", value, "stat-value")
            );
            container.append(card);
        });
    }

    function showDetails(view, ticket) {
        const container = $(view + "Details");
        container.replaceChildren();

        const close = element("button", "Close", "ticket-link");
        close.onclick = () => container.hidden = true;

        container.append(
            close,
            element("h2", ticket.title)
        );

        const fields = [
            ["Request number", ticket.businessKey],
            ["Ticket ID", ticket.id],
            ["Employee", ticket.employeeEmail],
            ["Category", ticket.category],
            ["Request type", ticket.requestType],
            ["Description", ticket.description],
            ["Priority", ticket.priority],
            ["Status", ticket.status],
            ["Created", formatDate(ticket.createdAt)]
        ];

        fields.forEach(([label, value]) => {
            container.append(
                element("strong", label),
                element("p", value || "-")
            );
        });


        if (view === "admin" && ticket.status !== "RESOLVED") {

            const action = ticket.status === "OPEN"
                ? "start"
                : "resolve";

            const button = element(
                "button",
                action === "start" ? "Start working" : "Resolve request",
                "admin-action-btn"
            );

            const message = element("p", "");

            button.onclick = async () => {
                const session = window.helpdeskSession;
                if (!session) return;

                button.disabled = true;
                message.textContent = "Updating request...";

                try {
                    const response = await fetch(
                        "/api/v1/tickets/" + ticket.id + "/" + action,
                        {
                            method: "POST",
                            headers: {
                                "Authorization": "Bearer " + session.token,
                                "X-Correlation-Id": crypto.randomUUID()
                            }
                        }
                    );

                    if (response.status === 401) {
                        window.helpdeskSession = null;
                        window.location.reload();
                        return;
                    }

                    const data = await response.json();

                    if (!response.ok) {
                        throw new Error(
                            "HTTP " + response.status + ": " +
                            (data.message || "Update failed")
                        );
                    }

                    await load(view);
                    showDetails(view, data);

                } catch (error) {
                    message.textContent = error.message;
                    button.disabled = false;
                }
            };

            container.append(button, message);
        }

        container.hidden = false;
        container.scrollIntoView({ behavior: "smooth" });
    }

    function render(view) {
        renderStats(view);

        const search = $(view + "Search").value.toLowerCase().trim();
        const status = $(view + "Status").value;
        const priority = $(view + "Priority").value;

        const tickets = state[view].filter(ticket => {
            const searchable = [
                ticket.title,
                ticket.businessKey,
                ticket.employeeEmail,
                ticket.category,
                ticket.requestType
            ].join(" ").toLowerCase();

            return searchable.includes(search)
                && (!status || ticket.status === status)
                && (!priority || ticket.priority === priority);
        });

        const rows = $(view + "Rows");
        rows.replaceChildren();

        $(view + "Message").textContent =
            tickets.length ? "" : "No requests found.";

        tickets.forEach(ticket => {
            const row = document.createElement("tr");

            const request = document.createElement("td");
            const link = element("button", ticket.title, "ticket-link");
            link.onclick = () => showDetails(view, ticket);

            request.append(
                link,
                element("div", ticket.businessKey, "stat-label")
            );

            const employee = element("td", ticket.employeeEmail || "-");

            const priorityCell = document.createElement("td");
            priorityCell.append(element(
                "span",
                ticket.priority,
                "ticket-priority priority-" + ticket.priority
            ));

            const statusCell = document.createElement("td");
            statusCell.append(element(
                "span",
                ticket.status.replaceAll("_", " "),
                "ticket-status status-" + ticket.status
            ));

            row.append(
                request,
                employee,
                priorityCell,
                statusCell,
                element("td", formatDate(ticket.createdAt))
            );

            rows.append(row);
        });
    }

    async function load(view) {
        const session = window.helpdeskSession;
        if (!session) return;

        if (view === "admin" &&
            !session.user.authorities.includes("ROLE_ADMIN")) {
            return;
        }

        const endpoint = view === "admin"
            ? "/api/v1/tickets/all"
            : "/api/v1/tickets/my";

        state[view] = [];
        $(view + "Rows").replaceChildren();
        $(view + "Stats").replaceChildren();
        $(view + "Details").hidden = true;
        $(view + "Message").textContent = "Loading requests...";

        try {
            const response = await fetch(endpoint, {
                headers: {
                    "Authorization": "Bearer " + session.token,
                    "X-Correlation-Id": crypto.randomUUID()
                }
            });

            if (response.status === 401) {
                window.helpdeskSession = null;
                window.location.reload();
                return;
            }

            const data = await response.json();

            if (!response.ok) {
                throw new Error(
                    "HTTP " + response.status + ": " +
                    (data.message || "Unable to load requests")
                );
            }

            state[view] = data;
            render(view);

        } catch (error) {
            $(view + "Message").textContent = error.message;
        }
    }

    ["requests", "admin"].forEach(view => {
        const observer = new MutationObserver(() => {
            if (!$(view + "View").hidden) load(view);
        });

        observer.observe($(view + "View"), {
            attributes: true,
            attributeFilter: ["hidden"]
        });

        $(view + "Search").oninput = () => render(view);
        $(view + "Status").onchange = () => render(view);
        $(view + "Priority").onchange = () => render(view);
        $(view + "Refresh").onclick = () => load(view);
    });
})();
