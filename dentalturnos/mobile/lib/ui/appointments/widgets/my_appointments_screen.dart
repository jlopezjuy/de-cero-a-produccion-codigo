import 'package:material_ui/material_ui.dart';

import '../../../domain/models/appointment.dart';
import '../../../utils/clinic_time.dart';
import '../../../utils/result.dart';
import '../../core/format.dart';
import '../../core/messages.dart';
import '../../core/themes/theme.dart';
import '../view_models/my_appointments_viewmodel.dart';

class MyAppointmentsScreen extends StatefulWidget {
  const MyAppointmentsScreen({super.key, required this.viewModel, this.onBook, this.onSignOut});

  final MyAppointmentsViewModel viewModel;

  /// Opens the booking flow. Null hides the button (used by tests of the list alone).
  final VoidCallback? onBook;
  final VoidCallback? onSignOut;

  @override
  State<MyAppointmentsScreen> createState() => _MyAppointmentsScreenState();
}

class _MyAppointmentsScreenState extends State<MyAppointmentsScreen> {
  @override
  void initState() {
    super.initState();
    widget.viewModel.cancel.addListener(_onCancelResult);
  }

  @override
  void dispose() {
    widget.viewModel.cancel.removeListener(_onCancelResult);
    super.dispose();
  }

  void _onCancelResult() {
    final result = widget.viewModel.cancel.result;
    if (result == null) return;
    final message = switch (result) {
      Ok() => 'Turno cancelado. La clínica ya lo sabe.',
      Error(:final error) => messageFor(error),
    };
    widget.viewModel.cancel.clearResult();
    ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(message)));
  }

  @override
  Widget build(BuildContext context) {
    final vm = widget.viewModel;
    return Scaffold(
      body: SafeArea(
        child: ListenableBuilder(
          listenable: Listenable.merge([vm, vm.load]),
          builder: (context, _) {
            if (vm.load.running && vm.upcoming.isEmpty && vm.history.isEmpty) {
              return const Center(child: CircularProgressIndicator());
            }
            if (vm.load.error) {
              return _Message(
                title: 'No pudimos traer tus turnos',
                body: messageFor((vm.load.result as Error).error),
                action: FilledButton(onPressed: vm.load.execute, child: const Text('Reintentar')),
              );
            }
            return RefreshIndicator(
              onRefresh: vm.load.execute,
              child: ListView(
                padding: const EdgeInsets.fromLTRB(20, 24, 20, 32),
                children: [
                  Row(
                    children: [
                      Expanded(child: Text('Mis turnos', style: Theme.of(context).textTheme.headlineMedium)),
                      if (widget.onSignOut != null) TextButton(onPressed: widget.onSignOut, child: const Text('Salir')),
                    ],
                  ),
                  const SizedBox(height: 4),
                  Text('Clínica Odontológica Barrio Sur', style: Theme.of(context).textTheme.bodySmall),
                  if (widget.onBook != null) ...[
                    const SizedBox(height: 16),
                    FilledButton.icon(onPressed: widget.onBook, icon: const Icon(Icons.add), label: const Text('Reservar turno')),
                  ],
                  const SizedBox(height: 24),
                  if (vm.upcoming.isEmpty)
                    const _Message(title: 'No tenés turnos próximos', body: 'Cuando reserves uno, va a aparecer acá.')
                  else ...[
                    _NextAppointment(appointment: vm.upcoming.first, viewModel: vm),
                    if (vm.upcoming.length > 1) ...[
                      const SizedBox(height: 28),
                      const _SectionTitle('Después'),
                      for (final a in vm.upcoming.skip(1)) _AppointmentRow(appointment: a, viewModel: vm),
                    ],
                  ],
                  if (vm.history.isNotEmpty) ...[
                    const SizedBox(height: 28),
                    const _SectionTitle('Anteriores'),
                    for (final a in vm.history) _AppointmentRow(appointment: a, viewModel: vm, past: true),
                  ],
                ],
              ),
            );
          },
        ),
      ),
    );
  }
}

class _NextAppointment extends StatelessWidget {
  const _NextAppointment({required this.appointment, required this.viewModel});

  final Appointment appointment;
  final MyAppointmentsViewModel viewModel;

  @override
  Widget build(BuildContext context) {
    final text = Theme.of(context).textTheme;
    final isTomorrow = clinicDay(appointment.startAt) == clinicDay(viewModel.now).add(const Duration(days: 1));
    final when = isTomorrow ? 'Mañana' : dayLabel(appointment.startAt);
    return Semantics(
      container: true,
      label: 'Tu próximo turno',
      child: Container(
        padding: const EdgeInsets.all(20),
        decoration: BoxDecoration(color: AppColors.sageSoft, borderRadius: BorderRadius.circular(14)),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text('TU PRÓXIMO TURNO', style: text.bodySmall!.copyWith(letterSpacing: 1.2, fontWeight: FontWeight.w700, color: AppColors.sage)),
            const SizedBox(height: 10),
            Row(
              crossAxisAlignment: CrossAxisAlignment.baseline,
              textBaseline: TextBaseline.alphabetic,
              children: [
                Flexible(child: Text(when, style: text.titleLarge)),
                const SizedBox(width: 10),
                Text(timeLabel(appointment.startAt), style: text.titleLarge!.copyWith(color: AppColors.sage, fontFeatures: const [FontFeature.tabularFigures()])),
              ],
            ),
            const SizedBox(height: 12),
            Text(appointment.dentistName, style: text.titleMedium),
            Text([appointment.specialty, appointment.office].where((p) => p.isNotEmpty).join(' · '), style: text.bodyMedium!.copyWith(color: AppColors.inkSoft)),
            if (appointment.reason != null) ...[
              const SizedBox(height: 6),
              Text(appointment.reason!, style: text.bodyMedium),
            ],
            const SizedBox(height: 16),
            _StatusChip(status: appointment.status),
            const SizedBox(height: 16),
            _CancelAction(appointment: appointment, viewModel: viewModel),
          ],
        ),
      ),
    );
  }
}

class _AppointmentRow extends StatelessWidget {
  const _AppointmentRow({required this.appointment, required this.viewModel, this.past = false});

  final Appointment appointment;
  final MyAppointmentsViewModel viewModel;
  final bool past;

  @override
  Widget build(BuildContext context) {
    final text = Theme.of(context).textTheme;
    final muted = past || appointment.status == AppointmentStatus.cancelled;
    return Container(
      padding: const EdgeInsets.symmetric(vertical: 14),
      decoration: const BoxDecoration(border: Border(bottom: BorderSide(color: AppColors.line))),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          SizedBox(
            width: 64,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(shortDayLabel(appointment.startAt), style: text.titleMedium!.copyWith(fontFamily: displayFont, fontWeight: FontWeight.w600, color: muted ? AppColors.inkSoft : AppColors.ink)),
                Text(timeLabel(appointment.startAt), style: text.bodySmall!.copyWith(fontFamily: displayFont, fontFeatures: const [FontFeature.tabularFigures()])),
              ],
            ),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  appointment.dentistName,
                  style: text.titleMedium!.copyWith(
                    color: muted ? AppColors.inkSoft : AppColors.ink,
                    decoration: appointment.status == AppointmentStatus.cancelled ? TextDecoration.lineThrough : null,
                  ),
                ),
                Text(appointment.reason ?? appointment.specialty, style: text.bodySmall),
                const SizedBox(height: 8),
                Row(
                  children: [
                    _StatusChip(status: appointment.status),
                    const Spacer(),
                    if (!past) _CancelAction(appointment: appointment, viewModel: viewModel, compact: true),
                  ],
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _StatusChip extends StatelessWidget {
  const _StatusChip({required this.status});

  final AppointmentStatus status;

  @override
  Widget build(BuildContext context) {
    final style = Theme.of(context).extension<AppointmentColors>()!.byStatus[status]!;
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
      decoration: BoxDecoration(color: style.background, borderRadius: BorderRadius.circular(999), border: Border.all(color: style.foreground.withValues(alpha: 0.25))),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Container(width: 6, height: 6, decoration: BoxDecoration(color: style.foreground, shape: BoxShape.circle)),
          const SizedBox(width: 6),
          Text(style.label, style: TextStyle(fontSize: 13, fontWeight: FontWeight.w700, color: style.foreground)),
        ],
      ),
    );
  }
}

class _CancelAction extends StatelessWidget {
  const _CancelAction({required this.appointment, required this.viewModel, this.compact = false});

  final Appointment appointment;
  final MyAppointmentsViewModel viewModel;
  final bool compact;

  @override
  Widget build(BuildContext context) {
    if (!viewModel.canCancel(appointment)) {
      return Text(
        compact ? 'Para cancelar, llamá' : 'Faltan menos de 24 h: para cancelar, llamá a la clínica.',
        style: Theme.of(context).textTheme.bodySmall,
      );
    }
    final button = compact
        ? TextButton(onPressed: () => _confirm(context), style: TextButton.styleFrom(foregroundColor: AppColors.terracottaInk, minimumSize: const Size(48, 48)), child: const Text('Cancelar'))
        : OutlinedButton(onPressed: () => _confirm(context), child: const Text('Cancelar turno'));
    return ListenableBuilder(
      listenable: viewModel.cancel,
      builder: (context, child) => viewModel.cancel.running ? const SizedBox(height: 48, child: Center(child: CircularProgressIndicator())) : child!,
      child: button,
    );
  }

  Future<void> _confirm(BuildContext context) async {
    final ok = await showModalBottomSheet<bool>(
      context: context,
      backgroundColor: AppColors.paper,
      builder: (context) => Padding(
        padding: const EdgeInsets.fromLTRB(20, 24, 20, 32),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Text('¿Cancelar el turno del ${dayLabel(appointment.startAt).toLowerCase()} a las ${timeLabel(appointment.startAt)}?', style: Theme.of(context).textTheme.titleLarge),
            const SizedBox(height: 8),
            Text('El horario queda libre para otro paciente.', style: Theme.of(context).textTheme.bodyMedium),
            const SizedBox(height: 20),
            FilledButton(
              style: FilledButton.styleFrom(backgroundColor: AppColors.terracottaInk),
              onPressed: () => Navigator.pop(context, true),
              child: const Text('Sí, cancelar'),
            ),
            const SizedBox(height: 8),
            OutlinedButton(onPressed: () => Navigator.pop(context, false), child: const Text('Volver')),
          ],
        ),
      ),
    );
    if (ok == true) await viewModel.cancel.execute(appointment.id);
  }
}

class _SectionTitle extends StatelessWidget {
  const _SectionTitle(this.text);
  final String text;

  @override
  Widget build(BuildContext context) =>
      Padding(padding: const EdgeInsets.only(bottom: 4), child: Text(text, style: Theme.of(context).textTheme.titleLarge!.copyWith(fontSize: 20)));
}

class _Message extends StatelessWidget {
  const _Message({required this.title, required this.body, this.action});

  final String title;
  final String body;
  final Widget? action;

  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.symmetric(vertical: 48, horizontal: 24),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Text(title, textAlign: TextAlign.center, style: Theme.of(context).textTheme.titleLarge),
            const SizedBox(height: 8),
            Text(body, textAlign: TextAlign.center, style: Theme.of(context).textTheme.bodyMedium!.copyWith(color: AppColors.inkSoft)),
            if (action != null) ...[const SizedBox(height: 20), action!],
          ],
        ),
      );
}
