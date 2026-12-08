package com.campus.dashboard.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.academic.entity.EduCourse;
import com.campus.academic.entity.EduOffering;
import com.campus.academic.mapper.EduCourseMapper;
import com.campus.academic.mapper.EduOfferingMapper;
import com.campus.dashboard.mapper.DashboardMapper;
import com.campus.dashboard.vo.NameValue;
import com.campus.dorm.entity.DormRoom;
import com.campus.dorm.mapper.DormRoomMapper;
import com.campus.hr.entity.HrTeacher;
import com.campus.hr.mapper.HrTeacherMapper;
import com.campus.student.entity.StuStudent;
import com.campus.student.mapper.StuStudentMapper;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final StuStudentMapper studentMapper;
    private final HrTeacherMapper teacherMapper;
    private final EduCourseMapper courseMapper;
    private final EduOfferingMapper offeringMapper;
    private final DormRoomMapper roomMapper;
    private final DashboardMapper dashboardMapper;

    public DashboardService(StuStudentMapper studentMapper, HrTeacherMapper teacherMapper,
                            EduCourseMapper courseMapper, EduOfferingMapper offeringMapper,
                            DormRoomMapper roomMapper, DashboardMapper dashboardMapper) {
        this.studentMapper = studentMapper;
        this.teacherMapper = teacherMapper;
        this.courseMapper = courseMapper;
        this.offeringMapper = offeringMapper;
        this.roomMapper = roomMapper;
        this.dashboardMapper = dashboardMapper;
    }

    public Map<String, Object> stats() {
        Map<String, Object> result = new LinkedHashMap<>();

        Map<String, Object> cards = new LinkedHashMap<>();
        cards.put("students", studentMapper.selectCount(
                new LambdaQueryWrapper<StuStudent>().eq(StuStudent::getStatus, 1)));
        cards.put("teachers", teacherMapper.selectCount(
                new LambdaQueryWrapper<HrTeacher>().eq(HrTeacher::getStatus, 1)));
        cards.put("courses", courseMapper.selectCount(null));
        cards.put("offerings", offeringMapper.selectCount(
                new LambdaQueryWrapper<EduOffering>().eq(EduOffering::getStatus, 1)));
        cards.put("rooms", roomMapper.selectCount(
                new LambdaQueryWrapper<DormRoom>().eq(DormRoom::getStatus, 1)));
        cards.put("occupiedBeds", dashboardMapper.occupiedBeds());
        cards.put("unpaidAmount", dashboardMapper.unpaidAmount());

        List<NameValue> deptStudents = dashboardMapper.deptStudentCount();
        List<NameValue> billStatus = dashboardMapper.billStatusCount();

        result.put("cards", cards);
        result.put("deptStudents", deptStudents);
        result.put("billStatus", billStatus);
        return result;
    }
}
