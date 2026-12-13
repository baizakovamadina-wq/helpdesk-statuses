(() => {
    const $ = id => document.getElementById(id);

    function renderProfile() {
        const session = window.helpdeskSession;

        if (!session) return;

        const user = session.user;

        const firstName = user.firstName || "";
        const lastName = user.lastName || "";

        const fullName = [firstName, lastName]
            .filter(Boolean)
            .join(" ") || user.username;

        const initials = (
            firstName.charAt(0) + lastName.charAt(0)
        ).toUpperCase() || user.username.charAt(0).toUpperCase();

        $("profileAvatar").textContent = initials;
        $("profileFullName").textContent = fullName;
        $("profileHeaderEmail").textContent = user.username;

        $("profileFirstName").textContent = firstName || "-";
        $("profileLastName").textContent = lastName || "-";
        $("profileEmail").textContent = user.username;

        $("profileRole").textContent =
            user.authorities.includes("ROLE_ADMIN")
                ? "Administrator"
                : "Employee";

        $("profileChangePassword").hidden =
            !user.passwordChangeAvailable;

        $("profilePasswordUnavailable").hidden =
            user.passwordChangeAvailable;
    }

    $("profileChangePassword").addEventListener("click", () => {
        window.openHelpdeskPasswordForm();
    });

    new MutationObserver(() => {
        if (!$("profileView").hidden) {
            renderProfile();
        }
    }).observe($("profileView"), {
        attributes: true,
        attributeFilter: ["hidden"]
    });

    document.addEventListener(
        "helpdesk:authenticated",
        renderProfile
    );

    window.addEventListener(
        "helpdesk:authenticated",
        renderProfile
    );
})();
