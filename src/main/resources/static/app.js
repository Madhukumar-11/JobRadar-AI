function setMsg(el, text, type = 'info') {
    el.textContent = text;
    el.className = 'msg ' + type + (text ? ' show' : '');
}

function requireLogin() {
    if (!sessionStorage.getItem('token')) location.href = 'index.html';
}

const logoutBtn = document.getElementById("logout");
if(logoutBtn) {
    logoutBtn.addEventListener("click", async function () {
        sessionStorage.removeItem('token');
        location.href = 'index.html';
    });
}

// Checking if the Token is expired or not, if expired then redirect to login page
async function authFetch(url, options = {}) {
    const res = await fetch(url, {
        ...options,
        headers: { ...(options.headers || {}), Authorization: 'Bearer ' + sessionStorage.getItem('token') }
    });
    if (res.status === 401 || res.status === 403) {
        sessionStorage.removeItem('token');
        location.href = 'index.html';
    }
    return res;
}

// For SignUp----
function validateSignUp() {
    const username = document.getElementById("username").value;
    const confirm_username = document.getElementById("confirm_username").value;
    const password = document.getElementById("password").value;
    const confirm_password = document.getElementById("confirm_password").value;

    if (username === "") {
        setMsg(document.getElementById('message'), 'Please enter a username.', 'error');
        return false;
    }

    if (confirm_username === "") {
        setMsg(document.getElementById('message'), 'Please confirm your username.', 'error');
        return false;
    }

    if (username !== confirm_username) {
        setMsg(document.getElementById('message'), 'Usernames do not match.', 'error');
        return false;
    }

    if (password === "") {
        setMsg(document.getElementById('message'), 'Please enter a password.', 'error');
        return false;
    }

    if (confirm_password === "") {
        setMsg(document.getElementById('message'), 'Please confirm your password.', 'error');
        return false;
    }

    if (password !== confirm_password) {
        setMsg(document.getElementById('message'), 'Passwords do not match.', 'error');
        return false;
    }

    return true;
}

async function handleSignUp(event){
    event.preventDefault();
    if(!validateSignUp()) return;
    const username = document.getElementById("username").value;
    const password = document.getElementById("password").value;
    const res = await fetch('/auth/signup',{
        method : 'POST',
        headers : {'content-type' : 'application/json'},
        body : JSON.stringify({username,password})
    })
    const message = document.getElementById("message");
    if (res.ok) {
        const loginRes = await fetch('/auth/login', { method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, password }) });
        if (loginRes.ok) {
            sessionStorage.setItem('token', (await loginRes.json()).token);
            location.href = 'dashboard.html';
        }
    }else{
        setMsg(message, await res.text(), 'error')
    }

}

// For Login----
async function handleLogin(event){
    event.preventDefault();
    const username = document.getElementById("username").value;
    const password = document.getElementById("password").value;
    const res = await fetch('/auth/login',{
        method : 'POST',
        headers : {'content-type' : 'application/json'},
        body : JSON.stringify({username,password})
    });
    const message = document.getElementById("message");
    if (!res.ok) {
        setMsg(message, await res.text(), 'error')
        return;
    }
    const data = await res.json();
    sessionStorage.setItem('token', data.token);
    location.href = 'dashboard.html';
}

function el(tag, cls, text) {
    const e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text !== undefined) e.textContent = text;
    return e;
}

function chips(items, cls) {
    const box = el('div', 'chips');
    for (const s of items) box.appendChild(el('span', 'chip ' + cls, s));
    return box;
}

// one card for both lists: job only (all jobs), or job + match (matched jobs)
function jobCard(job, match) {
    const card = el('div', 'job-card');
    card.appendChild(el('div', 'logo', (job.company || '?').trim().charAt(0).toUpperCase()));

    const main = el('div', 'job-main');
    main.append(el('h3', 'job-title', job.title), el('p', 'job-company', job.company));

    const meta = el('div', 'job-meta');
    meta.append(
        el('span', '', '💼 ' + (job.experience || 'Not specified')),
        el('span', '', '₹ ' + (job.salary || 'Not disclosed')),
        el('span', '', '📍 ' + (job.location || 'Not specified'))
    );
    main.appendChild(meta);

    if (job.description) main.appendChild(el('p', 'job-desc', job.description));

    if (match) {
        main.append(chips(match.matchingSkills, 'have'), chips(match.missingSkills, 'need'));
    } else if (job.skills) {
        const tags = el('div', 'tags');
        job.skills.split(',').map(s => s.trim()).filter(Boolean)
            .forEach(s => tags.appendChild(el('span', '', s)));
        main.appendChild(tags);
    }
    card.appendChild(main);

    const side = el('div', 'job-side');
    if (match) side.appendChild(el('span', 'pill', match.matchScore + '% match'));
    const url = job.applyUrl;
    if (url && (url.startsWith('https://') || url.startsWith('http://'))) {
        const a = el('a', 'btn primary', 'Apply');
        a.href = url; a.target = '_blank'; a.rel = 'noopener noreferrer';
        a.addEventListener('click', function(event) {
            const token = sessionStorage.getItem('token');
            if (!token) {
                event.preventDefault();
                const modal = document.getElementById('loginModal');
                if (modal) {
                    modal.classList.add('open');
                } else {
                    location.href = 'index.html';
                }
            }
        });
        side.appendChild(a);
    }
    card.appendChild(side);
    return card;
}


// Store all jobs received from backend
let allJobs = [];
// Load all jobs
async function loadJobs() {
    const box = document.getElementById('jobs');

    try {
        const res = await fetch('/jobs');
        if (!res.ok) {
            box.textContent = 'Could not load jobs.';
            return;
        }
        allJobs = await res.json();
        // Display all jobs initially
        renderJobs(allJobs);
        // Enable search functionality
        initializeJobSearch();
    } catch (error) {
        console.error('Error loading jobs:', error);
        box.textContent = 'Something went wrong while loading jobs.';
    }
}

// Display jobs dynamically
function renderJobs(jobs) {
    const box = document.getElementById('jobs');
    box.textContent = '';
    if (jobs.length === 0) {
        box.textContent = 'No jobs found matching your search.';
        return;
    }
    for (const job of jobs) {
        box.appendChild(jobCard(job));
    }
}

// Search functionality
function initializeJobSearch() {
    const searchInput = document.getElementById('jobSearch');
    const clearButton = document.getElementById('clearSearch');
    const resultCount = document.getElementById('searchCount');
    if (!searchInput) return;
    function searchJobs() {
        const keyword = searchInput.value
            .trim()
            .toLowerCase();
        const filteredJobs = allJobs.filter(job => {
            const searchableText = [
                job.title,
                job.company,
                job.location,
                job.experience,
                job.salary,
                job.description,
                job.skills
            ].filter(Boolean).join(' ').toLowerCase();
            return searchableText.includes(keyword);
        });
        renderJobs(filteredJobs);
        if (resultCount) {
            resultCount.textContent =
                `Showing ${filteredJobs.length} of ${allJobs.length} jobs`;
        }
    }
    searchInput.addEventListener('input', searchJobs);
    if (clearButton) {
        clearButton.addEventListener('click', () => {
            searchInput.value = '';
            searchJobs();
            searchInput.focus();
        });
    }
    searchJobs();
}
