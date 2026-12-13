(() => {
    const $ = id => document.getElementById(id);

    const catalog = {
        "General Requests": [
            ["Get technical assistance", "General IT questions and problems."],
            ["Request VPN access", "Connect securely to corporate resources."],
            ["Request a new account", "Get access to corporate systems."],
            ["Computer support", "Resolve desktop or laptop issues."],
            ["Request a desk phone", "Request telephone equipment."],
            ["Report a system issue", "Report a technical problem."]
        ],
        "Accounts & Access": [
            ["Resolve an account issue", "Get help accessing your account."],
            ["Request guest Wi-Fi", "Get temporary wireless access."],
            ["Request VPN access", "Request remote network access."],
            ["Request administrator access", "Request elevated permissions."],
            ["Request a new account", "Create a corporate account."],
            ["New employee onboarding", "Prepare IT access for a new employee."],
            ["Report a system issue", "Report an access-related problem."]
        ],
        "Computers & Equipment": [
            ["Get technical assistance", "Ask an IT specialist."],
            ["Computer support", "Resolve hardware problems."],
            ["Request new software", "Install approved applications."],
            ["Request new equipment", "Request corporate IT equipment."],
            ["Report a system issue", "Report a technical problem."]
        ],
        "Service Requests": [
            ["Report a system issue", "Report a service interruption."],
            ["Request new software", "Request application installation."]
        ],
        "Servers & Infrastructure": [
            ["Configure call forwarding", "Configure telephone services."],
            ["Report a system issue", "Report an infrastructure problem."]
        ]
    };

    let selected = "General Requests";

    function showView(id) {
        ["homeView", "profileView", "requestsView",
         "adminView", "analyticsView", "requestView"].forEach(view => {
            $(view).hidden = view !== id;
        });
        $("profileMenu").hidden = true;
    }

    function renderServices() {
        const query = $("serviceSearch").value.toLowerCase().trim();
        $("services").replaceChildren();

        const items = query
            ? Object.entries(catalog).flatMap(([category, services]) =>
                services.map(([name, description]) =>
                    [name, description, category]))
            : catalog[selected].map(([name, description]) =>
                [name, description, selected]);

        const matches = items.filter(item =>
            item.join(" ").toLowerCase().includes(query)
        );

        matches.forEach(([name, description, category]) => {
            const button = document.createElement("button");
            button.className = "service-card";

            const icon = document.createElement("span");
            icon.className = "service-icon";
            icon.textContent = "\u2699";

            const content = document.createElement("div");

            const title = document.createElement("div");
            title.className = "service-name";
            title.textContent = name;

            const desc = document.createElement("div");
            desc.className = "service-description";
            desc.textContent = description;

            content.append(title, desc);
            button.append(icon, content);

            button.addEventListener("click", () => {
                $("requestTitle").textContent = name;
                $("requestView").dataset.category = category;
                showView("requestView");
            });

            $("services").append(button);
        });

        if (!matches.length) {
            $("services").textContent = "No matching services found.";
        }
    }

    function renderCategories() {
        $("categories").replaceChildren();

        Object.keys(catalog).forEach(name => {
            const button = document.createElement("button");
            button.className = "category-button";
            button.textContent = name;

            if (name === selected) {
                button.classList.add("active");
            }

            button.addEventListener("click", () => {
                selected = name;
                $("serviceSearch").value = "";
                renderCategories();
                renderServices();
            });

            $("categories").append(button);
        });
    }

    document.addEventListener("helpdesk:authenticated", () => {
        const session = window.helpdeskSession;
        const user = session.user;
        const roles = user.authorities || [];

        document.querySelector(".header").hidden = true;
        document.querySelector(".login-container").hidden = true;
        $("portal").hidden = false;

        $("profileEmail").textContent = user.username;
        $("profileRole").textContent = roles.join(", ")
            .replaceAll("ROLE_", "");

        $("adminBtn").hidden = !roles.includes("ROLE_ADMIN");
        $("analyticsBtn").hidden = !roles.includes("ROLE_ADMIN");

        renderCategories();
        renderServices();
        showView("homeView");
    });

    $("homeBtn").onclick = () => showView("homeView");
    $("backBtn").onclick = () => showView("homeView");
    $("requestsBtn").onclick = () => showView("requestsView");
    $("viewProfileBtn").onclick = () => showView("profileView");

    $("adminBtn").onclick = () => {
        if (window.helpdeskSession?.user?.authorities
            ?.includes("ROLE_ADMIN")) {
            showView("adminView");
        }
    };

    $("analyticsBtn").onclick = () => {
        if (window.helpdeskSession?.user?.authorities
            ?.includes("ROLE_ADMIN")) {
            showView("analyticsView");
        }
    };
    $("profileBtn").onclick = () => {
        $("profileMenu").hidden = !$("profileMenu").hidden;
    };

    $("portalLogoutBtn").onclick = () => {
        window.helpdeskSession = null;
        window.location.reload();
    };

    $("serviceSearch").addEventListener("input", renderServices);

    setInterval(() => {
        const session = window.helpdeskSession;
        if (session && Date.now() >= session.expiresAt) {
            window.helpdeskSession = null;
            window.location.reload();
        }
    }, 1000);
})();
