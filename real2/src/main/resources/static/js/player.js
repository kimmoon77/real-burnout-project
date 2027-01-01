let youTube;

function loadYouTube() {
    youTube ??= new Promise((resolve, reject) => {
        window.onYouTubeIframeAPIReady = () => resolve(window.YT);
        const script = document.createElement('script');
        script.src = 'https://www.youtube.com/iframe_api';
        script.onerror = reject;
        document.head.append(script);
    });
    return youTube;
}

/** 유튜브 공식 플레이어로 바로 재생한다. 재생할 수 없으면 플레이어 대신 찾아 듣기 링크를 보여 준다. */
export async function playSong(box, link, videoId) {
    function showPlayer(visible) {
        box.hidden = !visible;
        link.hidden = visible;
    }

    box.dataset.video = videoId ?? '';
    box.replaceChildren();
    showPlayer(Boolean(videoId));
    if (!videoId) return;
    try {
        const YT = await loadYouTube();
        // 기다리는 동안 다른 노래로 바뀌었으면 그만둔다.
        if (box.dataset.video !== videoId) return;
        const target = document.createElement('div');
        box.replaceChildren(target);
        new YT.Player(target, {
            videoId,
            playerVars: { autoplay: 1, playsinline: 1, rel: 0 },
            events: { onError: () => showPlayer(false) }
        });
    } catch {
        showPlayer(false);
    }
}
