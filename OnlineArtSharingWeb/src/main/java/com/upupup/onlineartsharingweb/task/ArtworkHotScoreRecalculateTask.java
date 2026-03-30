package com.upupup.onlineartsharingweb.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.upupup.onlineartsharingweb.enums.ArtworkStatus;
import com.upupup.onlineartsharingweb.mapper.ArtworkMapper;
import com.upupup.onlineartsharingweb.pojo.Artwork;
import com.upupup.onlineartsharingweb.service.impl.ArtworkServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class ArtworkHotScoreRecalculateTask {

    @Autowired
    private ArtworkMapper artworkMapper;

    @Autowired
    private ArtworkServiceImpl artworkService;

/**
 * 作用：处理recalculateHotScores相关逻辑。
 * 输入：无。
 * 输出：无返回值。
 */
    @Scheduled(cron = "${hot-score.recalculate.cron:0 30 3 * * *}")
    public void recalculateHotScores() {
        List<Artwork> artworks = artworkMapper.selectList(
                new LambdaQueryWrapper<Artwork>()
                        .eq(Artwork::getStatus, ArtworkStatus.APPROVED)
        );

        for (Artwork artwork : artworks) {
            int recalculatedScore = artworkService.calculateCurrentHotScore(artwork);
            LocalDateTime lastActiveTime = artwork.getLastActiveTime() == null ? artwork.getCreateTime() : artwork.getLastActiveTime();
            artworkMapper.update(
                    null,
                    new LambdaUpdateWrapper<Artwork>()
                            .eq(Artwork::getId, artwork.getId())
                            .set(Artwork::getHotScore, recalculatedScore)
                            .set(lastActiveTime != null, Artwork::getLastActiveTime, lastActiveTime)
            );
        }
        artworkService.refreshAllHotArtworkCaches();
    }
}
