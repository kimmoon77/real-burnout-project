/** 서버에 요청을 보낸다. 실패하면 화면에 보여 줄 문장을 담은 Error를 던진다. */
async function api(path, options = {}) {
    const token = document.cookie.split('; ').find(c => c.startsWith('XSRF-TOKEN='))?.split('=')[1];
    let response;
    try {
        response = await fetch(path, { ...options, headers: { ...options.headers, 'X-XSRF-TOKEN': token ?? '' } });
    } catch {
        throw new Error('서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.');
    }
    if (response.status === 401 && !location.pathname.endsWith('/login.html')) {
        location.href = '/login.html';
    }
    const text = await response.text();
    if (!response.ok) {
        let message;
        try {
            message = JSON.parse(text).message;
        } catch {
            // 본문이 JSON이 아니면 아래의 기본 문장을 쓴다.
        }
        const error = new Error(message || '요청을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.');
        error.status = response.status;
        throw error;
    }
    return text ? JSON.parse(text) : null;
}

function postJson(path, body) {
    return api(path, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body)
    });
}

/** 사용자가 쓴 글이 HTML로 실행되지 않게 textContent로만 넣는다. */
function element(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined) node.textContent = text;
    return node;
}

function formatDay(createdAt) {
    return new Date(createdAt).toLocaleDateString('ko-KR', { month: 'long', day: 'numeric' });
}

document.querySelector('#logout')?.addEventListener('click', async () => {
    try {
        await api('/api/logout', { method: 'POST' });
        location.href = '/login.html';
    } catch (e) {
        alert(e.message);
    }
});
