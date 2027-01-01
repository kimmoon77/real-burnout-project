const MESSAGES = {
    'not-allowed': '마이크를 쓸 수 없습니다. 브라우저에서 마이크를 허용해 주세요.',
    'audio-capture': '마이크를 찾을 수 없습니다.',
    'no-speech': '말소리가 들리지 않았습니다. 다시 눌러 말해 주세요.'
};

/**
 * 브라우저에 들어 있는 음성 인식으로 말을 글자로 바꿔 입력 칸에 이어 적는다.
 * 지원하지 않는 브라우저에서는 버튼이 나타나지 않는다. 듣기를 멈추는 함수를 돌려준다.
 */
export function setUpVoice(button, textarea, showMessage) {
    const Recognition = window.SpeechRecognition ?? window.webkitSpeechRecognition;
    if (!Recognition) return () => {};

    const recognition = new Recognition();
    recognition.lang = 'ko-KR';
    recognition.continuous = true;
    recognition.interimResults = true;

    let listening = false;
    let before = '';

    function setListening(value) {
        listening = value;
        button.textContent = value ? '듣고 있어요. 누르면 멈춰요' : '말로 적기';
        button.setAttribute('aria-pressed', value);
        // 듣는 동안 직접 고친 글이 덮어써지지 않게 한다.
        textarea.readOnly = value;
    }

    recognition.onresult = event => {
        const spoken = Array.from(event.results, result => result[0].transcript.trim()).join(' ');
        textarea.value = `${before}${spoken}`.slice(0, textarea.maxLength);
    };
    recognition.onerror = event => {
        if (event.error !== 'aborted') {
            showMessage(MESSAGES[event.error] ?? '음성을 알아듣지 못했습니다. 다시 시도해 주세요.');
        }
    };
    recognition.onend = () => setListening(false);

    button.hidden = false;
    button.addEventListener('click', () => {
        if (listening) {
            recognition.stop();
            return;
        }
        showMessage('');
        before = textarea.value.trim() ? `${textarea.value.trim()} ` : '';
        recognition.start();
        setListening(true);
    });
    return () => {
        if (listening) recognition.stop();
    };
}
