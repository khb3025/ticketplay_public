/**
 * 대기열 시스템 JavaScript
 * 대규모 트래픽 시뮬레이션을 위한 대기열 관리
 */

class QueueManager {
    constructor(initialPosition = 0) {
        this.initialPosition = initialPosition;
        this.currentPosition = initialPosition;
        this.isActive = false;
        this.updateInterval = null;
        this.startTime = Date.now();

        // 통계
        this.stats = {
            totalWaiting: initialPosition,
            averageProcessingRate: 100, // 초당 처리 인원
            estimatedWaitTime: this.calculateWaitTime(initialPosition)
        };
    }

    /**
     * 대기 시간 계산
     */
    calculateWaitTime(position) {
        const seconds = Math.ceil(position / this.stats.averageProcessingRate);
        const minutes = Math.floor(seconds / 60);

        if (minutes < 1) {
            return '1분 이내';
        } else if (minutes < 10) {
            return `약 ${minutes}분`;
        } else {
            return `약 ${Math.ceil(minutes / 5) * 5}분`;
        }
    }

    /**
     * 대기열 시작
     */
    start() {
        if (this.isActive) {
            console.warn('Queue is already active');
            return;
        }

        this.isActive = true;
        this.startTime = Date.now();

        // 주기적으로 대기열 위치 업데이트
        this.scheduleNextUpdate();

        // 페이지 이탈 경고
        this.setupUnloadWarning();

        console.log('Queue started with position:', this.currentPosition);
    }

    /**
     * 다음 업데이트 스케줄링
     */
    scheduleNextUpdate() {
        if (!this.isActive || this.currentPosition <= 0) {
            return;
        }

        // 1~3초 사이 랜덤 간격으로 업데이트
        const delay = Math.random() * 2000 + 1000;

        setTimeout(() => {
            this.updatePosition();
            this.scheduleNextUpdate();
        }, delay);
    }

    /**
     * 대기열 위치 업데이트
     */
    updatePosition() {
        if (this.currentPosition <= 0) {
            this.complete();
            return;
        }

        const previousPosition = this.currentPosition;

        // 위치에 따라 처리 속도 조정
        let decreaseAmount;
        if (this.currentPosition > 10000) {
            // 10,000명 이상: 빠른 처리 (100-500명)
            decreaseAmount = Math.floor(Math.random() * 400) + 100;
        } else if (this.currentPosition > 1000) {
            // 1,000~10,000명: 중간 처리 (50-200명)
            decreaseAmount = Math.floor(Math.random() * 150) + 50;
        } else if (this.currentPosition > 100) {
            // 100~1,000명: 느린 처리 (10-50명)
            decreaseAmount = Math.floor(Math.random() * 40) + 10;
        } else {
            // 100명 이하: 매우 느린 처리 (1-10명)
            decreaseAmount = Math.floor(Math.random() * 9) + 1;
        }

        this.currentPosition = Math.max(0, this.currentPosition - decreaseAmount);

        // 이벤트 발생
        this.onPositionUpdate(this.currentPosition, previousPosition, decreaseAmount);

        // 진행률 계산
        const progress = ((this.initialPosition - this.currentPosition) / this.initialPosition) * 100;
        this.onProgressUpdate(Math.floor(progress));

        // 예상 대기 시간 업데이트
        const estimatedTime = this.calculateWaitTime(this.currentPosition);
        this.onWaitTimeUpdate(estimatedTime);

        // 처리 속도 업데이트
        const elapsedSeconds = (Date.now() - this.startTime) / 1000;
        const processedCount = this.initialPosition - this.currentPosition;
        this.stats.averageProcessingRate = Math.ceil(processedCount / elapsedSeconds);
    }

    /**
     * 대기열 완료
     */
    complete() {
        this.isActive = false;
        this.currentPosition = 0;

        console.log('Queue completed!');
        this.onComplete();
    }

    /**
     * 페이지 이탈 경고 설정
     */
    setupUnloadWarning() {
        window.addEventListener('beforeunload', (e) => {
            if (this.isActive && this.currentPosition > 0) {
                e.preventDefault();
                e.returnValue = '페이지를 떠나시면 대기열에서 이탈됩니다. 계속하시겠습니까?';
            }
        });
    }

    /**
     * 위치 업데이트 콜백
     */
    onPositionUpdate(current, previous, decrease) {
        // Override this method
        console.log(`Position updated: ${previous} -> ${current} (decreased by ${decrease})`);
    }

    /**
     * 진행률 업데이트 콜백
     */
    onProgressUpdate(progress) {
        // Override this method
        console.log(`Progress: ${progress}%`);
    }

    /**
     * 대기 시간 업데이트 콜백
     */
    onWaitTimeUpdate(time) {
        // Override this method
        console.log(`Estimated wait time: ${time}`);
    }

    /**
     * 완료 콜백
     */
    onComplete() {
        // Override this method
        console.log('Queue process completed');
    }

    /**
     * 중지
     */
    stop() {
        this.isActive = false;
        if (this.updateInterval) {
            clearInterval(this.updateInterval);
        }
    }
}

/**
 * 로그 관리자
 */
class QueueLogger {
    constructor(maxLogs = 5) {
        this.maxLogs = maxLogs;
        this.logs = [];
    }

    /**
     * 로그 추가
     */
    addLog(message) {
        const log = {
            message,
            timestamp: new Date(),
            id: Date.now()
        };

        this.logs.unshift(log);
        
        // 최대 개수 유지
        if (this.logs.length > this.maxLogs) {
            this.logs = this.logs.slice(0, this.maxLogs);
        }

        return log;
    }

    /**
     * 모든 로그 가져오기
     */
    getLogs() {
        return this.logs;
    }

    /**
     * 로그 초기화
     */
    clear() {
        this.logs = [];
    }
}

/**
 * 대기열 UI 업데이터
 */
class QueueUIUpdater {
    constructor(elements) {
        this.elements    = elements;
        this._initialAhead = null; // 진행률 계산 기준 (최초 진입 시 앞 대기 인원)
    }

    /**
     * 서버 응답 데이터로 전체 UI 일괄 업데이트
     * - 외부에서 개별 메서드를 직접 호출하지 않고 이것만 사용
     */
    update(data) {
        if (this._initialAhead === null) {
            this._initialAhead = data.ahead;
        }

        const progressPercent = this._initialAhead > 0
            ? Math.floor(((this._initialAhead - data.ahead) / this._initialAhead) * 100)
            : 100;

        this._updatePosition(data.ahead);
        this._updateWaitTime(this._calculateWaitTime(data.ahead));
        this._updateProgress(progressPercent);
        this._updateCurrentUsers(data.total);
    }

    /**
     * 로그 업데이트 (외부에서 직접 호출)
     */
    updateLogs(logs) {
        if (this.elements.logList) {
            this.elements.logList.innerHTML = logs.map(log => `
                <div class="log-item" style="animation: slideIn 0.3s ease-out;">
                    ${log.message}
                </div>
            `).join('');
        }
    }

    /**
     * 완료 상태 표시 (외부에서 직접 호출)
     */
    showComplete() {
        if (this.elements.waitingTitle) {
            this.elements.waitingTitle.textContent = '입장 완료!';
        }
        if (this.elements.waitingSubtitle) {
            this.elements.waitingSubtitle.textContent = '좌석 선택 페이지로 이동합니다...';
        }
    }

    // ── private ───────────────────────────────────────────────────────

    _updatePosition(ahead) {
        if (this.elements.queuePosition) {
            this.elements.queuePosition.textContent = ahead.toLocaleString();
        }
    }

    _updateWaitTime(time) {
        if (this.elements.waitingTime) {
            this.elements.waitingTime.textContent = time;
        }
    }

    _updateProgress(percent) {
        if (this.elements.progressFill) {
            this.elements.progressFill.style.width = percent + '%';
        }
        if (this.elements.progressPercent) {
            this.elements.progressPercent.textContent = percent;
        }
    }

    _updateCurrentUsers(total) {
        if (this.elements.currentUsers) {
            this.elements.currentUsers.textContent = total.toLocaleString() + '명';
        }
    }

    _calculateWaitTime(ahead) {
        const seconds = Math.ceil(ahead / 100);
        const minutes = Math.floor(seconds / 60);
        if (minutes < 1)       return '1분 이내';
        else if (minutes < 10) return `약 ${minutes}분`;
        else                   return `약 ${Math.ceil(minutes / 5) * 5}분`;
    }
}

// Export for use in other files
if (typeof module !== 'undefined' && module.exports) {
    module.exports = { QueueManager, QueueLogger, QueueUIUpdater };
}