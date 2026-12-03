import 'package:intl/intl.dart';
import 'package:material_ui/material_ui.dart';

import '../../utils/command.dart';
import '../../utils/result.dart';
import '../core/format.dart';
import '../core/messages.dart';
import '../core/themes/theme.dart';
import 'booking_viewmodel.dart';

/// The booking wizard. One step on screen at a time; the title says where the patient is.
class BookingScreen extends StatelessWidget {
  const BookingScreen({super.key, required this.viewModel});

  final BookingViewModel viewModel;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: Listenable.merge([viewModel, viewModel.loadSpecialties, viewModel.loadDentists, viewModel.loadSlots, viewModel.confirm]),
      builder: (context, _) {
        final vm = viewModel;
        return PopScope(
          canPop: !vm.canGoBack,
          onPopInvokedWithResult: (didPop, _) {
            if (!didPop) vm.back();
          },
          child: Scaffold(
            appBar: AppBar(
              backgroundColor: AppColors.paper,
              surfaceTintColor: Colors.transparent,
              title: Text(vm.booked != null ? 'Turno reservado' : _title(vm.step), style: Theme.of(context).textTheme.titleLarge),
              leading: vm.booked != null ? const SizedBox.shrink() : BackButton(onPressed: vm.canGoBack ? vm.back : () => Navigator.pop(context)),
            ),
            body: SafeArea(
              child: ListView(
                padding: const EdgeInsets.fromLTRB(20, 8, 20, 32),
                children: [
                  if (vm.booked == null) _Summary(vm),
                  if (vm.booked != null) _Done(vm) else _stepBody(context, vm),
                ],
              ),
            ),
          ),
        );
      },
    );
  }

  static String _title(BookingStep step) => switch (step) {
        BookingStep.specialty => '¿Qué necesitás?',
        BookingStep.dentist => 'Elegí profesional',
        BookingStep.day => 'Elegí el día',
        BookingStep.time => 'Elegí el horario',
        BookingStep.confirm => 'Confirmá tu turno',
      };

  Widget _stepBody(BuildContext context, BookingViewModel vm) {
    switch (vm.step) {
      case BookingStep.specialty:
        return _Loadable(
          command: vm.loadSpecialties,
          empty: vm.specialties.isEmpty,
          emptyText: 'Todavía no hay especialidades disponibles.',
          child: _Choices(
            labels: [for (final s in vm.specialties) s.name],
            onChoose: (i) => vm.chooseSpecialty(vm.specialties[i]),
          ),
        );
      case BookingStep.dentist:
        return _Loadable(
          command: vm.loadDentists,
          empty: vm.dentists.isEmpty,
          emptyText: 'No hay profesionales disponibles para esta especialidad.',
          child: _Choices(
            labels: [for (final d in vm.dentists) d.fullName],
            onChoose: (i) => vm.chooseDentist(vm.dentists[i]),
          ),
        );
      case BookingStep.day:
        return _Choices(
          labels: [for (final d in vm.days) toBeginningOfSentenceCase(DateFormat("EEEE d 'de' MMMM", 'es').format(d))],
          onChoose: (i) => vm.chooseDay(vm.days[i]),
        );
      case BookingStep.time:
        return _Loadable(
          command: vm.loadSlots,
          empty: vm.slots.isEmpty,
          emptyText: 'No quedan horarios este día. Probá con otro.',
          notice: vm.confirm.error ? messageFor((vm.confirm.result as Error).error) : null,
          child: Wrap(
            spacing: 10,
            runSpacing: 10,
            children: [
              for (final slot in vm.slots)
                SizedBox(width: 96, child: OutlinedButton(onPressed: () => vm.chooseSlot(slot), child: Text(timeLabel(slot.startAt)))),
            ],
          ),
        );
      case BookingStep.confirm:
        final slot = vm.slot!;
        final text = Theme.of(context).textTheme;
        return Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Container(
              padding: const EdgeInsets.all(20),
              decoration: BoxDecoration(color: AppColors.sageSoft, borderRadius: BorderRadius.circular(14)),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(dayLabel(slot.startAt), style: text.titleLarge),
                  Text(timeLabel(slot.startAt), style: text.titleLarge!.copyWith(color: AppColors.sage)),
                  const SizedBox(height: 12),
                  Text(vm.dentist!.fullName, style: text.titleMedium),
                  Text('${vm.specialty!.name} · ${slot.officeName}', style: text.bodyMedium),
                ],
              ),
            ),
            const SizedBox(height: 16),
            if (vm.confirm.error) ...[
              Semantics(liveRegion: true, child: Text(messageFor((vm.confirm.result as Error).error), style: text.bodyMedium!.copyWith(color: AppColors.terracottaInk))),
              const SizedBox(height: 12),
            ],
            FilledButton(
              onPressed: vm.confirm.running ? null : vm.confirm.execute,
              child: vm.confirm.running
                  ? const SizedBox(height: 20, width: 20, child: CircularProgressIndicator(strokeWidth: 2))
                  : const Text('Confirmar turno'),
            ),
          ],
        );
    }
  }
}

/// What the patient has chosen so far, so they never lose track.
class _Summary extends StatelessWidget {
  const _Summary(this.vm);
  final BookingViewModel vm;

  @override
  Widget build(BuildContext context) {
    final parts = [
      if (vm.specialty != null) vm.specialty!.name,
      if (vm.dentist != null) vm.dentist!.fullName,
      if (vm.day != null) DateFormat("EEEE d 'de' MMMM", 'es').format(vm.day!),
    ];
    if (parts.isEmpty) return const SizedBox.shrink();
    return Padding(
      padding: const EdgeInsets.only(bottom: 16),
      child: Text(parts.join(' · '), style: Theme.of(context).textTheme.bodySmall),
    );
  }
}

class _Done extends StatelessWidget {
  const _Done(this.vm);
  final BookingViewModel vm;

  @override
  Widget build(BuildContext context) {
    final a = vm.booked!;
    final text = Theme.of(context).textTheme;
    return Padding(
      padding: const EdgeInsets.only(top: 24),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Text('Listo, te esperamos.', style: text.headlineMedium),
          const SizedBox(height: 12),
          Text('${dayLabel(a.startAt)} a las ${timeLabel(a.startAt)}', style: text.titleMedium),
          Text('${a.dentistName} · ${a.office}', style: text.bodyMedium),
          const SizedBox(height: 8),
          Text('Podés cancelarlo hasta 24 h antes desde "Mis turnos".', style: text.bodySmall),
          const SizedBox(height: 24),
          FilledButton(onPressed: () => Navigator.pop(context, true), child: const Text('Ver mis turnos')),
        ],
      ),
    );
  }
}

class _Choices extends StatelessWidget {
  const _Choices({required this.labels, required this.onChoose});

  final List<String> labels;
  final void Function(int index) onChoose;

  @override
  Widget build(BuildContext context) => Column(
        children: [
          for (var i = 0; i < labels.length; i++)
            Container(
              decoration: const BoxDecoration(border: Border(bottom: BorderSide(color: AppColors.line))),
              child: ListTile(
                minVerticalPadding: 14,
                title: Text(labels[i], style: Theme.of(context).textTheme.titleMedium),
                trailing: const Icon(Icons.chevron_right),
                onTap: () => onChoose(i),
              ),
            ),
        ],
      );
}

/// Loading, error and empty states around a list that comes from the API.
class _Loadable extends StatelessWidget {
  const _Loadable({required this.command, required this.empty, required this.emptyText, required this.child, this.notice});

  final Command0<void> command;
  final bool empty;
  final String emptyText;
  final Widget child;
  final String? notice;

  @override
  Widget build(BuildContext context) {
    final text = Theme.of(context).textTheme;
    if (command.running && empty) {
      return const Padding(padding: EdgeInsets.symmetric(vertical: 48), child: Center(child: CircularProgressIndicator()));
    }
    if (command.error) {
      return Column(
        children: [
          const SizedBox(height: 32),
          Text(messageFor((command.result as Error).error), textAlign: TextAlign.center, style: text.bodyMedium),
          const SizedBox(height: 16),
          FilledButton(onPressed: command.execute, child: const Text('Reintentar')),
        ],
      );
    }
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        if (notice != null) ...[
          Semantics(liveRegion: true, child: Text(notice!, style: text.bodyMedium!.copyWith(color: AppColors.terracottaInk))),
          const SizedBox(height: 12),
        ],
        if (empty) Padding(padding: const EdgeInsets.symmetric(vertical: 32), child: Text(emptyText, textAlign: TextAlign.center, style: text.bodyMedium)) else child,
      ],
    );
  }
}
