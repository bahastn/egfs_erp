window.EGFS = (() => {
    function initializeNavigation() {
        const toggle = document.getElementById('sidebar-toggle');
        const sidebar = document.getElementById('sidebar');
        if (toggle && sidebar) {
            toggle.addEventListener('click', () => sidebar.classList.toggle('open'));
        }
        document.querySelectorAll('form[data-confirm]').forEach(form => {
            form.addEventListener('submit', event => {
                if (!window.confirm(form.dataset.confirm)) {
                    event.preventDefault();
                }
            });
        });
    }

    function initializeSearchSuggestions() {
        const form = document.querySelector('.global-search[data-suggestions-url]');
        if (!form) return;
        const input = form.querySelector('input[name="query"]');
        const group = form.querySelector('input[name="groupId"]');
        const panel = form.querySelector('.search-suggestions');
        if (!input || !group || !panel) return;
        let timer;
        let controller;
        input.addEventListener('input', () => {
            window.clearTimeout(timer);
            panel.hidden = true;
            if (input.value.trim().length < 2) return;
            timer = window.setTimeout(async () => {
                if (controller) controller.abort();
                controller = new AbortController();
                const parameters = new URLSearchParams({ groupId: group.value, query: input.value.trim() });
                try {
                    const response = await fetch(`${form.dataset.suggestionsUrl}?${parameters}`, {
                        headers: { 'Accept': 'application/json' }, signal: controller.signal
                    });
                    if (!response.ok) return;
                    const suggestions = await response.json();
                    panel.replaceChildren();
                    suggestions.forEach(account => {
                        const button = document.createElement('button');
                        button.type = 'button';
                        button.textContent = `${account.accountNumber} — ${account.name || account.englishName || ''}`;
                        button.addEventListener('click', () => {
                            input.value = account.accountNumber;
                            form.querySelector('input[name="field"]').value = 'ACCOUNT_NUMBER';
                            panel.hidden = true;
                            form.submit();
                        });
                        panel.appendChild(button);
                    });
                    panel.hidden = suggestions.length === 0;
                } catch (error) {
                    if (error.name !== 'AbortError') panel.hidden = true;
                }
            }, 220);
        });
        document.addEventListener('click', event => {
            if (!form.contains(event.target)) panel.hidden = true;
        });
    }

    function initializeTreeControls() {
        document.querySelectorAll('[data-tree-toggle]').forEach(button => {
            button.addEventListener('click', () => {
                const expanded = button.dataset.treeToggle === 'expand';
                document.querySelectorAll('.account-tree-list details').forEach(details => {
                    details.open = expanded;
                });
            });
        });
    }

    function renderAccountTypeChart(canvas, labels, values) {
        if (!canvas || typeof Chart === 'undefined') {
            return;
        }
        new Chart(canvas, {
            type: 'bar',
            data: {
                labels,
                datasets: [{
                    data: values,
                    backgroundColor: '#176b5b',
                    borderRadius: 5,
                    maxBarThickness: 48
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: { legend: { display: false } },
                scales: { y: { beginAtZero: true, ticks: { precision: 0 } } }
            }
        });
    }

    document.addEventListener('DOMContentLoaded', () => {
        initializeNavigation();
        initializeSearchSuggestions();
        initializeTreeControls();
    });
    return { renderAccountTypeChart };
})();
