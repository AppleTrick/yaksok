/**
 * 기능: 복용 알림
 * 하는 일: 알림 일정 하나를 보여 주고 먹음·나중에를 고르는 창
 * 주의: 어느 화면도 쓰지 않는다 (지금은 NotificationToast가 이 일을 한다)
 */
import { useState } from 'react';
import { Dialog, DialogHeader } from '@astryxdesign/core/Dialog';
import { VStack } from '@astryxdesign/core/VStack';
import { HStack } from '@astryxdesign/core/HStack';
import { Text } from '@astryxdesign/core/Text';
import { List, ListItem } from '@astryxdesign/core/List';
import { Badge } from '@astryxdesign/core/Badge';
import { Button } from '@astryxdesign/core/Button';
import { Schedule } from '@/features/notification/contexts/ScheduleContext';

interface NotificationModalProps {
    isOpen: boolean;
    onClose: () => void;
    schedule: Schedule;
    eventId: number;
    onConfirm: (scheduleId: string, itemId: string, supplementId: number) => Promise<{ success: boolean }>;
    onSnooze: (eventId: number) => Promise<{ success: boolean }>;
}

// 복용 시간에 앱 안에서 뜨는 알림 (Astryx Dialog)
export default function NotificationModal({ isOpen, onClose, schedule, eventId, onConfirm, onSnooze }: NotificationModalProps) {
    const [isProcessing, setIsProcessing] = useState(false);

    /** 먹음을 눌렀을 때 */
    const handleConfirmClick = async () => {
        setIsProcessing(true);
        for (const item of schedule.items) {
            // item.id에 supplementId가 들어 있다 (ScheduleContext에서 변환)
            if (!item.isTaken) await onConfirm(schedule.id, item.id, Number(item.id));
        }
        setIsProcessing(false);
        onClose();
    };

    /** 나중에를 눌렀을 때 */
    const handleSnoozeClick = async () => {
        setIsProcessing(true);
        await onSnooze(eventId);
        setIsProcessing(false);
        onClose();
    };

    return (
        <Dialog isOpen={isOpen} onOpenChange={(open) => !open && onClose()} width="min(400px, 100%)">
            <DialogHeader title="복용 시간이에요" subtitle={schedule.time} onOpenChange={(open) => !open && onClose()} />
            <VStack gap={4} padding={4}>
                <Text type="label" weight="semibold">복용할 영양제</Text>
                <List hasDividers>
                    {schedule.items.map((item) => (
                        <ListItem key={item.id} label={item.name} endContent={item.dosage ? <Badge label={`${item.dosage}정`} /> : undefined} />
                    ))}
                </List>
                <HStack gap={2}>
                    {/* 서버는 10분 뒤에 다시 알린다 (Notification.REMIND_INTERVAL) */}
                    <Button width="100%" label="10분 뒤 다시 알림" onClick={handleSnoozeClick} isDisabled={isProcessing} />
                    <Button width="100%" variant="primary" label="먹었어요" onClick={handleConfirmClick} isLoading={isProcessing} />
                </HStack>
            </VStack>
        </Dialog>
    );
}
