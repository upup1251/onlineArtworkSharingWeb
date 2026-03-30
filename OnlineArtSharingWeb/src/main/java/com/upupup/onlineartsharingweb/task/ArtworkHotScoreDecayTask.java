package com.upupup.onlineartsharingweb.task;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.upupup.onlineartsharingweb.enums.ArtworkStatus;
import com.upupup.onlineartsharingweb.mapper.ArtworkMapper;
import com.upupup.onlineartsharingweb.pojo.Artwork;
import com.upupup.onlineartsharingweb.service.impl.ArtworkServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ArtworkHotScoreDecayTask {

    @Autowired
    private ArtworkMapper artworkMapper;

    @Autowired
    private ArtworkServiceImpl artworkService;

    @Value("${hot-score.decay.factor:0.97}")
    private double decayFactor;

    @Value("${hot-score.decay.min-threshold:0}")
    private int minThreshold;

/**
 * 作用：处理decayHotScore相关逻辑。
 * 输入：无。
 * 输出：无返回值。
 */
    @Scheduled(cron = "${hot-score.decay.cron:0 0 3 * * *}")
    public void decayHotScore() {
        if (decayFactor < 0 || decayFactor > 1) {
            throw new IllegalArgumentException("hot-score.decay.factor must be between 0 and 1");
        }

        artworkMapper.update(
                null,
                new LambdaUpdateWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
                        .gt(Artwork::getHotScore, minThreshold)
                        .setSql("hot_score = GREATEST(FLOOR(COALESCE(hot_score, 0) * " + decayFactor + "), " + minThreshold + ")")
        );
        artworkService.refreshAllHotArtworkCaches();
    }
}
