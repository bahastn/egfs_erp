window.addEventListener('DOMContentLoaded', () => {
    const form = document.getElementById('journal-form');
    const table = document.getElementById('lines-table');
    const addButton = document.getElementById('add-line');
    if (!form || !table || !addButton) return;

    const config = window.journalLinesConfig || { suggestionsUrl: '/accounts/suggestions', messages: {} };

    function reindex() {
        table.querySelectorAll('tbody tr').forEach((row, index) => {
            row.querySelector('.line-number').textContent = String(index + 1);
            row.querySelectorAll('input, .invalid-feedback').forEach(element => {
                const name = element.getAttribute('name');
                const id = element.getAttribute('id');
                if (name) element.setAttribute('name', name.replace(/lines\[\d+\]/, `lines[${index}]`));
                if (id) element.setAttribute('id', id.replace(/lines\d+/, `lines${index}`));
            });
            row.querySelectorAll('input').forEach(element => {
                if (element.classList.contains('is-invalid')) element.classList.remove('is-invalid');
            });
            row.querySelectorAll('.invalid-feedback').forEach(element => element.remove());
        });
        updateTotals();
    }

    function parseValue(value) {
        const trimmed = String(value).trim();
        return trimmed === '' ? 0 : parseFloat(trimmed) || 0;
    }

    function updateTotals() {
        let debit = 0;
        let credit = 0;
        table.querySelectorAll('tbody tr').forEach(row => {
            debit += parseValue(row.querySelector('.debit-input')?.value);
            credit += parseValue(row.querySelector('.credit-input')?.value);
        });
        const debitElement = document.getElementById('total-debit');
        const creditElement = document.getElementById('total-credit');
        const differenceElement = document.getElementById('difference');
        if (debitElement) debitElement.textContent = debit.toFixed(4);
        if (creditElement) creditElement.textContent = credit.toFixed(4);
        if (differenceElement) differenceElement.textContent = (debit - credit).toFixed(4);
    }

    function attachSuggestion(input) {
        const row = input.closest('.journal-line');
        const hidden = row.querySelector('.account-number-input');
        const panel = row.querySelector('.account-suggestions');
        if (!hidden || !panel) return;

        let timer;
        let controller;
        input.addEventListener('input', () => {
            window.clearTimeout(timer);
            panel.hidden = true;
            hidden.value = '';
            const query = input.value.trim();
            if (query.length < 2) return;
            timer = window.setTimeout(async () => {
                if (controller) controller.abort();
                controller = new AbortController();
                try {
                    const response = await fetch(config.suggestionsUrl + encodeURIComponent(query), {
                        headers: { 'Accept': 'application/json' },
                        signal: controller.signal
                    });
                    if (!response.ok) return;
                    const suggestions = await response.json();
                    panel.replaceChildren();
                    suggestions.forEach(account => {
                        const button = document.createElement('button');
                        button.type = 'button';
                        button.textContent = `${account.accountNumber} — ${account.name || account.englishName || ''}`;
                        button.addEventListener('click', () => {
                            hidden.value = account.accountNumber;
                            input.value = button.textContent;
                            panel.hidden = true;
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
            if (!row.contains(event.target)) panel.hidden = true;
        });
    }

    function createLine() {
        const index = table.querySelectorAll('tbody tr').length;
        const tr = document.createElement('tr');
        tr.className = 'journal-line';
        tr.innerHTML = `
            <td class="line-number">${index + 1}</td>
            <td>
                <div class="position-relative account-lookup">
                    <input type="hidden" name="lines[${index}].accountNumber" class="account-number-input">
                    <input type="text" class="form-control account-lookup-input" placeholder="${config.messages.accountPlaceholder || 'Account'}" autocomplete="off">
                    <div class="search-suggestions account-suggestions" hidden></div>
                </div>
            </td>
            <td><input type="number" step="0.0001" min="0" name="lines[${index}].debitAmount" class="form-control debit-input"></td>
            <td><input type="number" step="0.0001" min="0" name="lines[${index}].creditAmount" class="form-control credit-input"></td>
            <td><input type="text" maxlength="255" name="lines[${index}].description" class="form-control"></td>
            <td><button type="button" class="btn btn-sm btn-outline-danger remove-line">${config.messages.remove || 'Remove'}</button></td>
        `;
        attachSuggestion(tr.querySelector('.account-lookup-input'));
        tr.querySelector('.debit-input').addEventListener('input', updateTotals);
        tr.querySelector('.credit-input').addEventListener('input', updateTotals);
        tr.querySelector('.remove-line').addEventListener('click', () => {
            tr.remove();
            reindex();
        });
        return tr;
    }

    addButton.addEventListener('click', () => {
        table.querySelector('tbody').appendChild(createLine());
        reindex();
    });

    table.querySelectorAll('.journal-line').forEach(row => {
        const lookup = row.querySelector('.account-lookup-input');
        if (lookup) attachSuggestion(lookup);
        row.querySelector('.debit-input')?.addEventListener('input', updateTotals);
        row.querySelector('.credit-input')?.addEventListener('input', updateTotals);
        row.querySelector('.remove-line')?.addEventListener('click', () => {
            row.remove();
            reindex();
        });
    });

    updateTotals();
});
