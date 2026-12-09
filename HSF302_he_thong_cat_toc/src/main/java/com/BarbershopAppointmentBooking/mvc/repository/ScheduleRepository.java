package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.*;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import com.BarbershopAppointmentBooking.mvc.utils.TimeRange;
import jakarta.persistence.*;
import org.springframework.stereotype.Repository;
import java.time.*;
import java.util.List;
import java.util.function.Function;
import com.BarbershopAppointmentBooking.mvc.dto.*;

@Repository
public class ScheduleRepository {
    @PersistenceContext private EntityManager em;

    public <T> T get(Class<T> type, Long id) {
        T value = id == null ? null : em.find(type, id);
        if (value == null) throw new ScheduleException("Không tìm thấy dữ liệu yêu cầu.");
        return value;
    }
    public <T> List<T> query(Class<T> type, String jpql, Object... params) {
        var q = em.createQuery(jpql, type);
        for (int i = 0; i < params.length; i += 2) q.setParameter((String) params[i], params[i + 1]);
        return q.getResultList();
    }
    public <T> T save(T value) { em.persist(value); return value; }
    public <E> void removeDto(Function<EntityManager,E> convertToEntity) {
        E entity=convertToEntity.apply(em);
        em.remove(em.merge(entity));
    }
    public void flush() { em.flush(); }
    public void refresh(Object value) { em.refresh(value); }
    public <E,D> D getDto(Class<E> type, Long id, Function<E,D> convertToDto) {
        return convertToDto.apply(get(type,id));
    }
    public <E,D> List<D> queryDto(Class<E> type, Function<E,D> convertToDto, String jpql, Object... params) {
        return query(type,jpql,params).stream().map(convertToDto).toList();
    }
    /** Conversions are supplied explicitly by each service; managed entities never escape this call. */
    public <E,D> D saveDto(Function<EntityManager,E> convertToEntity, Function<E,D> convertToDto) {
        E entity=convertToEntity.apply(em);
        Object id=em.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(entity);
        if (id==null) em.persist(entity);
        else entity=em.merge(entity);
        return convertToDto.apply(entity);
    }
    public BranchDto lockBranchDto(Long id) { return BranchDto.convertToDto(lockBranch(id)); }
    public BarberDto lockBarberDto(Long id) { return BarberDto.convertToDto(lockBarber(id)); }
    public <E,D> D refreshDto(Class<E> type, Long id, Function<E,D> convertToDto) {
        E entity=get(type,id);
        // Preserve writes made earlier in this transaction before re-reading under the lock.
        em.flush(); em.refresh(entity); return convertToDto.apply(entity);
    }
    public Branch lockBranch(Long id) {
        Branch branch = em.find(Branch.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (branch == null) throw new ScheduleException("Không tìm thấy chi nhánh.");
        return branch;
    }
    /** All writers lock branch first, then barber; TV4 must use the same order. */
    public Barber lockBarber(Long id) {
        var barber = get(Barber.class, id);
        lockBranch(barber.getBranch().getId());
        em.lock(barber, LockModeType.PESSIMISTIC_WRITE);
        em.flush();
        em.refresh(barber);
        return barber;
    }
    public List<BranchSchedule> branchHours(Long id, TimeRange r) {
        return query(BranchSchedule.class, "from BranchSchedule s where s.branch.id=:id and s.status='ACTIVE' "
                + "and s.startsAt<:end and s.endsAt>:start order by s.startsAt", "id", id, "start", r.start(), "end", r.end());
    }
    public List<BarberSchedule> calendar(Long id, TimeRange r) {
        return query(BarberSchedule.class, "from BarberSchedule s where s.barber.id=:id and s.status='ACTIVE' "
                + "and s.startsAt<:end and s.endsAt>:start order by s.startsAt", "id", id, "start", r.start(), "end", r.end());
    }
    public List<ScheduleTemplate> templates(Long id, LocalDate from, LocalDate to) {
        return query(ScheduleTemplate.class, "from ScheduleTemplate t where t.barber.id=:id and t.status='ACTIVE' "
                + "and t.effectiveFrom<=:to and (t.effectiveTo is null or t.effectiveTo>=:from) order by t.startsLocal",
                "id", id, "from", from, "to", to);
    }
    public List<BarberLeave> leaves(Long barberId) {
        if (barberId == null) return query(BarberLeave.class, "from BarberLeave l order by l.createdAt desc");
        return query(BarberLeave.class, "from BarberLeave l where l.barber.id=:id order by l.createdAt desc", "id", barberId);
    }
    public List<BranchScheduleDto> branchHoursDtos(Long id, TimeRange r) {
        return branchHours(id,r).stream().map(BranchScheduleDto::convertToDto).toList();
    }
    public List<BarberScheduleDto> calendarDtos(Long id, TimeRange r) {
        return calendar(id,r).stream().map(BarberScheduleDto::convertToDto).toList();
    }
    public List<ScheduleTemplateDto> templateDtos(Long id, LocalDate from, LocalDate to) {
        return templates(id,from,to).stream().map(ScheduleTemplateDto::convertToDto).toList();
    }
    public List<BarberLeaveDto> leaveDtos(Long id) {
        return leaves(id).stream().map(BarberLeaveDto::convertToDto).toList();
    }
}
