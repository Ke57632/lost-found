package com.campus.lostfound.service;

import com.campus.lostfound.common.PageResult;
import com.campus.lostfound.dto.ClaimApplyDTO;
import com.campus.lostfound.dto.ClaimAuditDTO;
import com.campus.lostfound.dto.ClaimVO;
import com.campus.lostfound.dto.ClaimVerifyDTO;

import java.util.List;

public interface ClaimService {

    ClaimVO apply(ClaimApplyDTO dto);

    List<ClaimVO> listMy(Long userId);

    PageResult<ClaimVO> pageForAdmin(int page, int size, Integer status);

    ClaimVO audit(Long id, ClaimAuditDTO dto);

    ClaimVO verify(Long id, ClaimVerifyDTO dto);
}
