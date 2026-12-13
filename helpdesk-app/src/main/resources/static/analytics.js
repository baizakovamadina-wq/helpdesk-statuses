(() => {
    const $ = id => document.getElementById(id);

    let requestVersion = 0;

    function element(tag, text, className) {
        const node = document.createElement(tag);
        node.textContent = text ?? "";
        if (className) node.className = className;
        return node;
    }

    function formatDuration(minutes) {
        if (minutes === null || minutes === undefined) {
            return "No data";
        }

        const seconds = Math.round(Number(minutes) * 60);

        if (seconds < 60) {
            return seconds + " sec";
        }

        if (seconds < 3600) {
            return Math.floor(seconds / 60) + " min";
        }

        return (seconds / 3600).toFixed(1) + " hrs";
    }

    async function api(path, session) {
        const response = await fetch(
            "/api/v1/analytics/" + path,
            {
                headers: {
                    "Authorization": "Bearer " + session.token,
                    "X-Correlation-Id": crypto.randomUUID()
                },
                cache: "no-store"
            }
        );

        if (response.status === 401) {
            window.helpdeskSession = null;
            window.location.reload();
            throw new Error("Session expired");
        }

        if (!response.ok) {
            throw new Error(
                "HTTP " + response.status +
                " - Unable to load analytics. Correlation ID: " +
                (response.headers.get("X-Correlation-Id") || "-")
            );
        }

        return response.json();
    }

    function renderCards(id, items) {
        const container = $(id);
        container.replaceChildren();

        items.forEach(([label, value]) => {
            const card = element("div", "", "stat-card");

            card.append(
                element("div", label, "stat-label"),
                element("div", value, "stat-value")
            );

            container.append(card);
        });
    }

    function renderBreakdown(id, rows, key, colors) {
        const container = $(id);
        container.replaceChildren();

        const total = rows.reduce(
            (sum, row) => sum + Number(row.total), 0
        );

        if (!rows.length) {
            container.textContent = "No data available.";
            return;
        }

        rows.forEach(row => {
            const name = row[key];
            const count = Number(row.total);
            const percent = total ? count / total * 100 : 0;

            const item = element(
                "div", "", "analytics-bar-row"
            );

            const label = element(
                "div", "", "analytics-bar-label"
            );

            label.append(
                element("span", name),
                element(
                    "strong",
                    count + " (" + percent.toFixed(1) + "%)"
                )
            );

            const track = element(
                "div", "", "analytics-bar-track"
            );

            const fill = element(
                "div", "", "analytics-bar-fill"
            );

            fill.style.width = percent + "%";
            fill.style.background =
                colors[name] || "#0052cc";

            track.append(fill);
            item.append(label, track);
            container.append(item);
        });
    }

    function renderOverview(data) {
        const s = data.summary;

        renderCards("analyticsSummary", [
            ["Total requests", s.total],
            ["Open", s.open],
            ["In progress", s.in_progress],
            ["Resolved", s.resolved]
        ]);

        renderCards("analyticsToday", [
            ["Created today", data.today.created],
            ["Resolved today", data.today.resolved]
        ]);

        renderCards("analyticsPerformance", [
            [
                "Average time to start",
                formatDuration(
                    data.performance.avg_response_minutes
                )
            ],
            [
                "Average resolution time",
                formatDuration(
                    data.performance.avg_resolution_minutes
                )
            ]
        ]);

        renderBreakdown(
            "analyticsPriorities",
            data.priorities,
            "priority",
            {
                LOW: "#6b778c",
                MEDIUM: "#ffab00",
                HIGH: "#ff7452",
                CRITICAL: "#de350b"
            }
        );

        renderBreakdown(
            "analyticsCategories",
            data.categories,
            "category",
            {}
        );
    }

    function svgElement(tag, attributes, text) {
        const node = document.createElementNS(
            "http://www.w3.org/2000/svg", tag
        );

        Object.entries(attributes).forEach(([key, value]) => {
            node.setAttribute(key, value);
        });

        if (text !== undefined) {
            node.textContent = text;
        }

        return node;
    }

    function renderChart(rows) {
        const container = $("analyticsChart");
        container.replaceChildren();

        const created = rows.reduce(
            (sum, row) => sum + Number(row.created), 0
        );

        const resolved = rows.reduce(
            (sum, row) => sum + Number(row.resolved), 0
        );

        $("analyticsPeriodTotals").textContent =
            "Created: " + created +
            " | Resolved: " + resolved;

        if (!rows.length) {
            container.textContent = "No activity available.";
            return;
        }

        const width = 900;
        const height = 320;

        const left = 55;
        const right = 20;
        const top = 20;
        const bottom = 50;

        const chartWidth = width - left - right;
        const chartHeight = height - top - bottom;

        const maximum = Math.max(
            1,
            ...rows.map(row =>
                Math.max(
                    Number(row.created),
                    Number(row.resolved)
                )
            )
        );

        const tick = Math.max(1, Math.ceil(maximum / 5));
        const scale = tick * 5;

        const svg = svgElement("svg", {
            viewBox: "0 0 " + width + " " + height,
            role: "img",
            "aria-label": "Daily created and resolved tickets"
        });

        for (let i = 0; i <= 5; i++) {
            const value = scale * i / 5;
            const y = top + chartHeight -
                chartHeight * i / 5;

            svg.append(
                svgElement("line", {
                    x1: left,
                    y1: y,
                    x2: width - right,
                    y2: y,
                    stroke: "#dfe1e6"
                }),
                svgElement("text", {
                    x: left - 10,
                    y: y + 4,
                    "text-anchor": "end",
                    "font-size": 12,
                    fill: "#6b778c"
                }, value)
            );
        }

        const step = chartWidth / rows.length;
        const barWidth = Math.min(28, step * 0.35);

        rows.forEach((row, index) => {
            const x = left + index * step + step / 2;

            [
                ["created", "#0052cc", x - barWidth],
                ["resolved", "#00875a", x]
            ].forEach(([key, color, position]) => {
                const value = Number(row[key]);
                const barHeight = value / scale * chartHeight;

                const bar = svgElement("rect", {
                    x: position,
                    y: top + chartHeight - barHeight,
                    width: barWidth,
                    height: barHeight,
                    fill: color,
                    rx: 2
                });

                bar.append(svgElement(
                    "title", {},
                    row.day + " | " + key + ": " + value
                ));

                svg.append(bar);
            });

            const interval = Math.ceil(rows.length / 8);

            if (index % interval === 0 ||
                index === rows.length - 1) {

                svg.append(svgElement("text", {
                    x: x,
                    y: height - 20,
                    "text-anchor": "middle",
                    "font-size": 11,
                    fill: "#6b778c"
                }, String(row.day).slice(5, 10)));
            }
        });

        container.append(svg);
    }

    async function load() {
        const session = window.helpdeskSession;

        if (!session?.user?.authorities
            ?.includes("ROLE_ADMIN")) {
            return;
        }

        const version = ++requestVersion;

        $("analyticsMessage").textContent =
            "Loading analytics...";

        $("analyticsRefresh").disabled = true;

        try {
            const days = $("analyticsPeriod").value;

            const [overview, trends] = await Promise.all([
                api("overview", session),
                api("trends?days=" + days, session)
            ]);

            if (version !== requestVersion ||
                window.helpdeskSession !== session) {
                return;
            }

            renderOverview(overview);
            renderChart(trends);

            $("analyticsMessage").textContent =
                "Last updated: " +
                new Date().toLocaleString("en-GB", {
                    timeZone: "Asia/Almaty"
                }) + " (Almaty)";

        } catch (error) {
            if (version === requestVersion) {
                $("analyticsMessage").textContent =
                    error.message + ". Displayed data may be outdated.";
            }

        } finally {
            if (version === requestVersion) {
                $("analyticsRefresh").disabled = false;
            }
        }
    }

    $("analyticsRefresh").onclick = load;
    $("analyticsPeriod").onchange = load;

    const observer = new MutationObserver(() => {
        if (!$("analyticsView").hidden) {
            load();
        }
    });

    observer.observe($("analyticsView"), {
        attributes: true,
        attributeFilter: ["hidden"]
    });
})();
