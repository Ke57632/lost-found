package com.campus.lostfound.service;

import com.campus.lostfound.dto.NameValueVO;
import com.campus.lostfound.dto.OverviewVO;
import com.campus.lostfound.dto.RecentMatchVO;
import com.campus.lostfound.dto.TrendVO;

import java.util.List;

public interface DashboardService {

    OverviewVO overview();

    List<TrendVO> trend(int days);

    List<NameValueVO> category();

    List<NameValueVO> location(int limit);

    List<RecentMatchVO> recent(int limit);

    /** 数据变更后清掉概览缓存 */
    void evictCache();
}
