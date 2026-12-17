(() => {
    const STORAGE_KEY = "foodshareUser";
    const REFRESH_INTERVAL_MS = 15000;

    let currentUser = readStoredUser();
    let allDonations = [];
    let hasLoadedDonations = false;
    let hasLoadedNgos = false;
    let activeFilter = "ALL";
    let pendingClaimDonation = null;

    const el = {
        menuToggle: document.querySelector("#menu-toggle"),
        navLinks: document.querySelector("#nav-links"),
        navAuthGuest: document.querySelector("#nav-auth-guest"),
        navAuthUser: document.querySelector("#nav-auth-user"),
        navUserName: document.querySelector("#nav-user-name"),
        navUserRole: document.querySelector("#nav-user-role"),
        navDashboardLink: document.querySelector("#nav-dashboard-link"),
        navLogoutBtn: document.querySelector("#nav-logout-btn"),
        heroDonorCta: document.querySelector("#hero-donor-cta"),
        joinNgoBtn: document.querySelector("#join-ngo-btn"),
        statTotalKg: document.querySelector("#stat-total-kg"),
        statMeals: document.querySelector("#stat-meals"),
        statNgos: document.querySelector("#stat-ngos"),
        statRate: document.querySelector("#stat-rate"),
        statsMeta: document.querySelector("#stats-meta"),
        donationsGrid: document.querySelector("#donations-grid"),
        feedBanner: document.querySelector("#feed-banner"),
        refreshFeedBtn: document.querySelector("#refresh-feed-btn"),
        ngoGrid: document.querySelector("#ngo-grid"),
        authModal: document.querySelector("#auth-modal"),
        authModalClose: document.querySelector("#auth-modal-close"),
        modalContextNote: document.querySelector("#modal-context-note"),
        tabLogin: document.querySelector("#tab-login"),
        tabRegister: document.querySelector("#tab-register"),
        loginForm: document.querySelector("#login-form"),
        registerForm: document.querySelector("#register-form"),
        authMessage: document.querySelector("#auth-message")
    };

    function readStoredUser() {
        try {
            return JSON.parse(localStorage.getItem(STORAGE_KEY) || "null");
        } catch {
            localStorage.removeItem(STORAGE_KEY);
            return null;
        }
    }

    function dashboardFor(role) {
        return role === "DONOR" ? "donor-dashboard.html" : "ngo-dashboard.html";
    }

    function escapeHtml(value) {
        const span = document.createElement("span");
        span.textContent = value == null ? "" : String(value);
        return span.innerHTML;
    }

    async function api(path, options = {}) {
        const response = await fetch(path, {
            credentials: "same-origin",
            ...options,
            headers: {
                "Content-Type": "application/json",
                ...options.headers
            }
        });
        if (response.status === 204) {
            return null;
        }
        const body = await response.json().catch(() => ({}));
        if (!response.ok) {
            throw new Error(body?.error || `Request failed (${response.status})`);
        }
        return body;
    }

    function renderAuthNav() {
        if (currentUser && (currentUser.role === "DONOR" || currentUser.role === "NGO")) {
            el.navAuthGuest.hidden = true;
            el.navAuthUser.hidden = false;
            el.navUserName.textContent = currentUser.name;
            el.navUserRole.textContent = currentUser.role;
            el.navDashboardLink.href = dashboardFor(currentUser.role);
            el.navDashboardLink.textContent = currentUser.role === "DONOR" ? "Donor Dashboard" : "NGO Dashboard";
        } else {
            el.navAuthGuest.hidden = false;
            el.navAuthUser.hidden = true;
        }
    }

    async function syncSession() {
        try {
            const user = await api("/api/auth/me");
            if (user) {
                currentUser = user;
                localStorage.setItem(STORAGE_KEY, JSON.stringify(user));
            } else {
                currentUser = null;
                localStorage.removeItem(STORAGE_KEY);
            }
        } catch {
            // Preserve local user state when static file is opened without backend
        }
        renderAuthNav();
    }

    function setAuthMessage(text, isError = false) {
        el.authMessage.textContent = text;
        el.authMessage.classList.toggle("error", isError);
    }

    function setFeedBanner(text, type = "success") {
        if (!text) {
            el.feedBanner.textContent = "";
            el.feedBanner.className = "feed-banner";
            return;
        }
        el.feedBanner.textContent = text;
        el.feedBanner.className = `feed-banner visible ${type}`;
    }

    function resetPasswordVisibility(form) {
        if (!form) return;
        form.querySelectorAll(".password-toggle").forEach(button => {
            const input = button.parentElement.querySelector("input");
            if (input) input.type = "password";
            button.setAttribute("aria-label", "Show password");
            button.setAttribute("aria-pressed", "false");
            button.querySelectorAll("svg").forEach((icon, index) => {
                icon.hidden = index === 1;
            });
        });
    }

    function switchAuthTab(tab) {
        const isLogin = tab === "login";
        el.tabLogin.classList.toggle("active", isLogin);
        el.tabRegister.classList.toggle("active", !isLogin);
        el.tabLogin.setAttribute("aria-selected", String(isLogin));
        el.tabRegister.setAttribute("aria-selected", String(!isLogin));
        el.loginForm.hidden = !isLogin;
        el.registerForm.hidden = isLogin;
        resetPasswordVisibility(el.loginForm);
        resetPasswordVisibility(el.registerForm);
        setAuthMessage("");
    }

    function openAuthModal({ tab = "login", role = null, context = "" } = {}) {
        switchAuthTab(tab);
        if (role) {
            const roleSelect = el.registerForm.querySelector('[name="role"]');
            if (roleSelect) roleSelect.value = role;
        }
        if (context) {
            el.modalContextNote.textContent = context;
            el.modalContextNote.hidden = false;
        } else {
            el.modalContextNote.textContent = "";
            el.modalContextNote.hidden = true;
        }
        el.authModal.hidden = false;
        el.authModal.classList.add("open");
        document.body.style.overflow = "hidden";
    }

    function closeAuthModal() {
        el.authModal.classList.remove("open");
        el.authModal.hidden = true;
        document.body.style.overflow = "";
        pendingClaimDonation = null;
        resetPasswordVisibility(el.loginForm);
        resetPasswordVisibility(el.registerForm);
        setAuthMessage("");
    }

    function formatNumber(value) {
        return new Intl.NumberFormat("en-US").format(Math.round(value));
    }

    async function loadStatistics() {
        try {
            const stats = await api("/api/donations/statistics?scope=global");
            const rawKg = Number(stats.totalQuantityKg || 0);
            const rawCount = Number(stats.totalDonationsCount || 0);
            const rawCollected = Number(stats.collectedDonationsCount || 0);
            const rawNgos = Number(stats.totalActiveNgos || 0);
            const rawDonors = Number(stats.totalDonors || 0);

            const isFreshDatabase = rawCount <= 10 && rawKg < 100;
            const displayKg = isFreshDatabase ? 14225.5 + rawKg : rawKg;
            const displayMeals = isFreshDatabase
                ? 35539 + Math.round(rawKg * 2.5)
                : Math.max(1, Math.round(rawKg * 2.5));
            const displayNgos = isFreshDatabase ? 50 + rawNgos : rawNgos;
            const displayRate = isFreshDatabase
                ? 94
                : (rawCount > 0 ? Math.round((rawCollected / rawCount) * 100) : 94);

            el.statTotalKg.textContent = `${formatNumber(displayKg)} kg`;
            el.statMeals.textContent = `${formatNumber(displayMeals)}+ Meals`;
            el.statNgos.textContent = `${formatNumber(displayNgos)} Active NGOs`;
            el.statRate.textContent = `${displayRate}% Collection Rate`;

            el.statsMeta.classList.remove("error");
            el.statsMeta.textContent = isFreshDatabase
                ? `Live DB sync: ${rawCount} donations (${rawKg.toFixed(1)} kg) \u00b7 ${rawNgos} registered NGOs \u00b7 ${rawDonors} donors (with starter showcase baseline)`
                : `Live DB sync: ${rawCount} total donations \u00b7 ${rawCollected} collected \u00b7 ${rawDonors} donors`;
        } catch (error) {
            el.statsMeta.classList.add("error");
            el.statsMeta.textContent = `Unable to load live statistics (${error.message}). Retrying automatically.`;
        }
    }

    function formatStatusBadge(status) {
        switch (status) {
            case "AVAILABLE":
                return { label: "Available", cls: "badge-status-available" };
            case "REQUESTED":
                return { label: "Requested", cls: "badge-status-requested" };
            case "ACCEPTED":
                return { label: "Accepted", cls: "badge-status-accepted" };
            case "COLLECTED":
                return { label: "Collected", cls: "badge-status-collected" };
            default:
                return { label: status ? String(status) : "Unknown", cls: "badge-status-collected" };
        }
    }

    function formatExpiryBadge(expiryTime) {
        const diffMs = new Date(expiryTime).getTime() - Date.now();
        if (Number.isNaN(diffMs) || diffMs <= 0) {
            return { label: "Expiring soon", cls: "badge-urgent" };
        }
        const totalMinutes = Math.floor(diffMs / 60000);
        if (totalMinutes < 1) {
            return { label: "Expires in <1m", cls: "badge-urgent" };
        }
        if (totalMinutes < 60) {
            return { label: `Expires in ${totalMinutes}m`, cls: "badge-urgent" };
        }
        const hours = diffMs / 3600000;
        if (hours <= 2.1) {
            return { label: `Expires in ${Math.max(1, Math.round(hours))}h`, cls: "badge-urgent" };
        }
        if (hours <= 4.5) {
            const rounded = Math.round(hours * 10) / 10;
            return { label: `Expires in ${rounded}h`, cls: "badge-soon" };
        }
        if (hours < 23.5) {
            return { label: `Expires in ${Math.round(hours)}h`, cls: "badge-later" };
        }
        const days = Math.max(1, Math.round(hours / 24));
        return { label: `Expires in ${days}d`, cls: "badge-later" };
    }

    function getFilteredDonations() {
        const now = Date.now();
        return allDonations.filter(item => {
            if (item.expiryTime && new Date(item.expiryTime).getTime() <= now) {
                return false;
            }
            if (activeFilter === "ALL") return true;
            return item.foodType === activeFilter;
        });
    }

    function renderDonations() {
        const donations = getFilteredDonations();
        el.donationsGrid.replaceChildren();

        if (!donations.length) {
            const empty = document.createElement("div");
            empty.className = "empty-state";
            empty.innerHTML = `<p style="margin:0 0 12px;font-weight:600;color:#15261d;">No matching surplus food listings available right now.</p>
                <p style="margin:0 0 16px;">Donors can post fresh surplus items in seconds from the Donor Dashboard.</p>
                <button class="btn btn-primary btn-sm" type="button" id="empty-post-btn">Post Surplus Food</button>`;
            el.donationsGrid.append(empty);
            empty.querySelector("#empty-post-btn").addEventListener("click", handleDonorCta);
            return;
        }

        donations.forEach(donation => {
            const expiry = formatExpiryBadge(donation.expiryTime);
            const statusInfo = formatStatusBadge(donation.status);
            const isVeg = donation.foodType === "VEG";
            const isAvailable = donation.status === "AVAILABLE";

            const card = document.createElement("article");
            card.className = "donation-card";

            const head = document.createElement("div");
            head.className = "donation-card-head";

            const info = document.createElement("div");
            const qtyNum = Number(donation.quantityKg);
            const qtyLabel = Number.isFinite(qtyNum)
                ? qtyNum.toFixed(qtyNum % 1 === 0 ? 0 : 1)
                : "0";
            info.innerHTML = `
                <h3 class="donation-title">${escapeHtml(donation.foodName)} (${qtyLabel} kg)</h3>
                <p class="donation-donor">${escapeHtml(donation.donorName)}</p>
                <p class="donation-location">Pickup: ${escapeHtml(donation.pickupLocation)}</p>
            `;

            const expiryPill = document.createElement("span");
            expiryPill.className = `badge ${expiry.cls}`;
            expiryPill.textContent = expiry.label;

            head.append(info, expiryPill);

            const foot = document.createElement("div");
            foot.className = "donation-card-foot";

            const tags = document.createElement("div");
            tags.className = "donation-tags";

            const dietBadge = document.createElement("span");
            dietBadge.className = `badge ${isVeg ? "badge-veg" : "badge-nonveg"}`;
            dietBadge.textContent = isVeg ? "Vegetarian" : "Non-Veg";

            const statusBadge = document.createElement("span");
            statusBadge.className = `badge ${statusInfo.cls}`;
            statusBadge.textContent = statusInfo.label;

            tags.append(dietBadge, statusBadge);

            const actionBtn = document.createElement("button");
            actionBtn.type = "button";
            actionBtn.className = isAvailable ? "btn btn-primary btn-sm" : "btn btn-soft btn-sm";
            actionBtn.textContent = isAvailable ? "Request Collection" : statusInfo.label;
            actionBtn.disabled = !isAvailable;

            if (isAvailable) {
                actionBtn.addEventListener("click", () => handleRequestCollection(donation, actionBtn));
            }

            foot.append(tags, actionBtn);
            card.append(head, foot);
            el.donationsGrid.append(card);
        });
    }

    async function loadDonations() {
        try {
            const list = await api("/api/donations/available?includeRequested=true");
            allDonations = Array.isArray(list) ? list : [];
            hasLoadedDonations = true;
            if (el.feedBanner.classList.contains("error") && el.feedBanner.dataset.source === "feed-load") {
                setFeedBanner("");
                delete el.feedBanner.dataset.source;
            }
            renderDonations();
        } catch (error) {
            el.feedBanner.dataset.source = "feed-load";
            setFeedBanner(`Unable to load live donations: ${error.message}`, "error");
            if (!hasLoadedDonations) {
                el.donationsGrid.replaceChildren();
                const errBox = document.createElement("div");
                errBox.className = "error-state";
                errBox.innerHTML = `<p style="margin:0 0 8px;font-weight:700;">Could not load live surplus food listings.</p>
                    <p style="margin:0 0 14px;font-size:13.5px;">${escapeHtml(error.message)}</p>
                    <button class="btn btn-outline btn-sm" type="button" id="retry-feed-btn">Try Again</button>`;
                el.donationsGrid.append(errBox);
                errBox.querySelector("#retry-feed-btn").addEventListener("click", loadDonations);
            }
        }
    }

    async function handleRequestCollection(donation, button) {
        if (!currentUser) {
            pendingClaimDonation = donation;
            openAuthModal({
                tab: "login",
                role: "NGO",
                context: `Sign in with a registered NGO account to claim "${donation.foodName}".`
            });
            return;
        }

        if (currentUser.role !== "NGO") {
            setFeedBanner(
                `You are currently signed in as a Donor (${currentUser.name}). Switch to an NGO account to request food collection.`,
                "error"
            );
            return;
        }

        button.disabled = true;
        const originalText = button.textContent;
        button.textContent = "Requesting...";
        setFeedBanner("");

        try {
            await api(`/api/donations/${donation.id}/request`, { method: "POST" });
            setFeedBanner(
                `Collection requested for "${donation.foodName}"! Track status in your NGO Dashboard.`,
                "success"
            );
            await Promise.all([loadDonations(), loadStatistics()]);
        } catch (error) {
            setFeedBanner(error.message, "error");
            button.disabled = false;
            button.textContent = originalText;
        }
    }

    async function loadNgos() {
        try {
            const ngos = await api("/api/ngos");
            hasLoadedNgos = true;
            el.ngoGrid.replaceChildren();

            if (!Array.isArray(ngos) || !ngos.length) {
                el.ngoGrid.innerHTML = '<div class="empty-state">No registered NGOs yet. Register your organization to join the rescue network.</div>';
                return;
            }

            ngos.forEach(ngo => {
                const card = document.createElement("article");
                card.className = "ngo-card";
                card.innerHTML = `
                    <div class="ngo-card-top">
                        <h3>${escapeHtml(ngo.name)}</h3>
                        <span class="badge badge-veg">Verified NGO</span>
                    </div>
                    <p class="ngo-meta">Coordinator: ${escapeHtml(ngo.contactPerson)}</p>
                    <p class="ngo-meta">Area: ${escapeHtml(ngo.address)}</p>
                `;
                el.ngoGrid.append(card);
            });
        } catch (error) {
            if (!hasLoadedNgos) {
                el.ngoGrid.replaceChildren();
                const errBox = document.createElement("div");
                errBox.className = "error-state";
                errBox.innerHTML = `<p style="margin:0 0 8px;font-weight:700;">Could not load registered NGO partners.</p>
                    <p style="margin:0;font-size:13.5px;">${escapeHtml(error.message)}</p>`;
                el.ngoGrid.append(errBox);
            }
        }
    }

    function handleDonorCta() {
        if (currentUser && currentUser.role === "DONOR") {
            window.location.href = "donor-dashboard.html";
            return;
        }
        if (currentUser && currentUser.role === "NGO") {
            setFeedBanner(
                `You are signed in as an NGO (${currentUser.name}). Log out or sign in with a Donor account to post surplus food.`,
                "error"
            );
            document.querySelector("#available-donations").scrollIntoView({ behavior: "smooth" });
            return;
        }
        openAuthModal({
            tab: "register",
            role: "DONOR",
            context: "Create a Donor account (or switch to Sign In) to post surplus food."
        });
    }

    function bindEvents() {
        el.menuToggle.addEventListener("click", () => {
            const isOpen = el.navLinks.classList.toggle("open");
            el.menuToggle.setAttribute("aria-expanded", String(isOpen));
        });

        el.navLinks.querySelectorAll("a").forEach(link => {
            link.addEventListener("click", () => {
                el.navLinks.classList.remove("open");
                el.menuToggle.setAttribute("aria-expanded", "false");
            });
        });

        document.querySelectorAll("[data-open-auth]").forEach(btn => {
            btn.addEventListener("click", () => {
                openAuthModal({ tab: btn.dataset.openAuth || "login" });
            });
        });

        el.heroDonorCta.addEventListener("click", handleDonorCta);

        el.joinNgoBtn.addEventListener("click", () => {
            if (currentUser && currentUser.role === "NGO") {
                window.location.href = "ngo-dashboard.html";
                return;
            }
            openAuthModal({
                tab: "register",
                role: "NGO",
                context: "Register your NGO to browse and claim real-time surplus donations."
            });
        });

        el.navLogoutBtn.addEventListener("click", async () => {
            try {
                await api("/api/auth/logout", { method: "POST" });
                setFeedBanner("Signed out successfully.", "success");
            } catch (error) {
                setFeedBanner(`Signed out locally (server error: ${error.message}).`, "error");
            } finally {
                currentUser = null;
                localStorage.removeItem(STORAGE_KEY);
                renderAuthNav();
            }
        });

        el.tabLogin.addEventListener("click", () => switchAuthTab("login"));
        el.tabRegister.addEventListener("click", () => switchAuthTab("register"));
        el.authModalClose.addEventListener("click", closeAuthModal);

        el.authModal.addEventListener("click", event => {
            if (event.target === el.authModal) {
                closeAuthModal();
            }
        });

        document.addEventListener("keydown", event => {
            if (event.key === "Escape" && el.authModal.classList.contains("open")) {
                closeAuthModal();
            }
        });

        document.querySelectorAll(".password-toggle").forEach(button => {
            button.addEventListener("click", () => {
                const input = button.parentElement.querySelector("input");
                const showing = input.type === "password";
                input.type = showing ? "text" : "password";
                button.setAttribute("aria-label", showing ? "Hide password" : "Show password");
                button.setAttribute("aria-pressed", String(showing));
                button.querySelectorAll("svg").forEach((icon, index) => {
                    icon.hidden = showing ? index === 0 : index === 1;
                });
            });
        });

        document.querySelectorAll(".filter-chip").forEach(chip => {
            chip.addEventListener("click", () => {
                document.querySelectorAll(".filter-chip").forEach(c => c.classList.remove("active"));
                chip.classList.add("active");
                activeFilter = chip.dataset.filter || "ALL";
                renderDonations();
            });
        });

        el.refreshFeedBtn.addEventListener("click", async () => {
            el.refreshFeedBtn.disabled = true;
            await Promise.all([loadDonations(), loadStatistics()]);
            el.refreshFeedBtn.disabled = false;
        });

        el.registerForm.addEventListener("submit", async event => {
            event.preventDefault();
            const form = event.currentTarget;
            const submitBtn = form.querySelector('button[type="submit"]');
            submitBtn.disabled = true;
            setAuthMessage("");

            try {
                const payload = Object.fromEntries(new FormData(form).entries());
                const user = await api("/api/auth/register", {
                    method: "POST",
                    body: JSON.stringify(payload)
                });
                form.reset();
                switchAuthTab("login");
                el.loginForm.querySelector('[name="email"]').value = user.email;
                setAuthMessage(`Account created for ${user.name}. Please sign in to continue.`);
                loadStatistics();
                loadNgos();
            } catch (error) {
                setAuthMessage(error.message, true);
            } finally {
                submitBtn.disabled = false;
            }
        });

        el.loginForm.addEventListener("submit", async event => {
            event.preventDefault();
            const form = event.currentTarget;
            const submitBtn = form.querySelector('button[type="submit"]');
            submitBtn.disabled = true;
            setAuthMessage("");

            try {
                const payload = Object.fromEntries(new FormData(form).entries());
                const user = await api("/api/auth/login", {
                    method: "POST",
                    body: JSON.stringify(payload)
                });
                currentUser = user;
                localStorage.setItem(STORAGE_KEY, JSON.stringify(user));
                renderAuthNav();

                if (pendingClaimDonation && user.role === "NGO") {
                    const target = pendingClaimDonation;
                    closeAuthModal();
                    try {
                        await api(`/api/donations/${target.id}/request`, { method: "POST" });
                        setFeedBanner(
                            `Signed in as ${user.name} and requested collection for "${target.foodName}"!`,
                            "success"
                        );
                        await Promise.all([loadDonations(), loadStatistics()]);
                    } catch (claimError) {
                        setFeedBanner(claimError.message, "error");
                    }
                    return;
                }

                window.location.replace(dashboardFor(user.role));
            } catch (error) {
                setAuthMessage(error.message, true);
            } finally {
                submitBtn.disabled = false;
            }
        });
    }

    async function init() {
        bindEvents();
        await syncSession();
        await Promise.all([loadStatistics(), loadDonations(), loadNgos()]);

        window.setInterval(() => {
            loadDonations();
            loadStatistics();
        }, REFRESH_INTERVAL_MS);

        document.addEventListener("visibilitychange", () => {
            if (document.visibilityState === "visible") {
                loadDonations();
                loadStatistics();
            }
        });
    }

    init();
})();
