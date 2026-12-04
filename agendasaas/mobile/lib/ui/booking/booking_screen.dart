import 'package:material_ui/material_ui.dart';

import '../../utils/company_clock.dart';
import '../../utils/result.dart';
import '../core/format.dart';
import '../core/messages.dart';
import '../core/themes/theme.dart';
import 'booking_viewmodel.dart';

/// CU4: service -> professional -> day -> time -> confirm. Pops `true` once the booking exists.
class BookingScreen extends StatefulWidget {
  const BookingScreen({super.key, required this.viewModel});

  final BookingViewModel viewModel;

  @override
  State<BookingScreen> createState() => _BookingScreenState();
}

class _BookingScreenState extends State<BookingScreen> {
  BookingViewModel get vm => widget.viewModel;

  @override
  void initState() {
    super.initState();
    vm.loadCatalog.execute();
  }

  static const _titles = {
    BookingStep.service: 'Elegí un servicio',
    BookingStep.professional: 'Elegí con quién',
    BookingStep.day: 'Elegí un día',
    BookingStep.time: 'Elegí un horario',
    BookingStep.confirm: 'Confirmá tu reserva',
  };

  Future<void> _confirm() async {
    await vm.confirm.execute();
    if (vm.booked != null && mounted) Navigator.pop(context, true);
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: Listenable.merge([vm, vm.loadCatalog, vm.loadSlots, vm.confirm]),
      builder: (context, _) {
        final catalog = vm.catalog;
        return PopScope(
          canPop: catalog == null || vm.step == BookingStep.service,
          onPopInvokedWithResult: (didPop, _) {
            if (!didPop) vm.back();
          },
          child: Scaffold(
            appBar: AppBar(
              backgroundColor: AppColors.surface,
              title: Text(_titles[vm.step]!),
              leading: BackButton(onPressed: () => vm.back() ? null : Navigator.pop(context)),
            ),
            body: catalog == null ? _loading() : _body(context, catalog.company.timezone),
          ),
        );
      },
    );
  }

  Widget _loading() {
    if (vm.loadCatalog.result is Error) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(messageFor((vm.loadCatalog.result as Error).error), textAlign: TextAlign.center),
              const SizedBox(height: 12),
              OutlinedButton(onPressed: vm.loadCatalog.execute, child: const Text('Reintentar')),
            ],
          ),
        ),
      );
    }
    return const Center(child: CircularProgressIndicator());
  }

  Widget _body(BuildContext context, String timezone) {
    final clock = CompanyClock(timezone);
    final text = Theme.of(context).textTheme;
    final catalog = vm.catalog!;
    return switch (vm.step) {
      BookingStep.service => _list([
        for (final s in catalog.services)
          _Choice(title: s.name, subtitle: '${s.durationMinutes} min · ${priceLabel(s.price)}', onTap: () => vm.chooseService(s)),
      ]),
      BookingStep.professional => _list([
        for (final p in catalog.professionals)
          _Choice(title: p.name, subtitle: catalog.branchName(p.branchId), onTap: () => vm.chooseProfessional(p)),
      ]),
      BookingStep.day => _list([for (final d in vm.days) _Choice(title: calendarDayLabel(d), onTap: () => vm.chooseDay(d))]),
      BookingStep.time => ListView(
        padding: const EdgeInsets.all(16),
        children: [
          if (vm.slotTaken) ...[
            Semantics(liveRegion: true, child: Text('Ese horario se acaba de ocupar. Elegí otro.', style: text.bodyMedium!.copyWith(color: AppColors.danger))),
            const SizedBox(height: 12),
          ],
          if (vm.loadSlots.running)
            const Center(child: Padding(padding: EdgeInsets.all(24), child: CircularProgressIndicator()))
          else if (vm.loadSlots.result is Error)
            Text(messageFor((vm.loadSlots.result as Error).error), style: text.bodyMedium!.copyWith(color: AppColors.danger))
          else if (vm.slots.isEmpty)
            Text('No quedan horarios ese día. Probá con otro.', style: text.bodyMedium)
          else
            Wrap(
              spacing: 8,
              runSpacing: 8,
              children: [for (final s in vm.slots) OutlinedButton(onPressed: () => vm.chooseSlot(s), child: Text(timeLabel(clock, s)))],
            ),
        ],
      ),
      BookingStep.confirm => ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(vm.service!.name, style: text.titleMedium),
                  const SizedBox(height: 4),
                  Text('Con ${vm.professional!.name}', style: text.bodyMedium),
                  Text('${dayLabel(clock, vm.slot!)} · ${timeLabel(clock, vm.slot!)}', style: text.bodyMedium),
                  Text('${vm.service!.durationMinutes} min · ${priceLabel(vm.service!.price)}', style: text.bodySmall),
                ],
              ),
            ),
          ),
          const SizedBox(height: 16),
          if (vm.confirm.result is Error) ...[
            Semantics(liveRegion: true, child: Text(messageFor((vm.confirm.result as Error).error), style: text.bodyMedium!.copyWith(color: AppColors.danger))),
            const SizedBox(height: 12),
          ],
          FilledButton(
            onPressed: vm.confirm.running ? null : _confirm,
            child: vm.confirm.running ? const SizedBox(height: 20, width: 20, child: CircularProgressIndicator(strokeWidth: 2)) : const Text('Confirmar'),
          ),
        ],
      ),
    };
  }

  Widget _list(List<Widget> children) => ListView(padding: const EdgeInsets.all(16), children: children);
}

class _Choice extends StatelessWidget {
  const _Choice({required this.title, required this.onTap, this.subtitle});

  final String title;
  final String? subtitle;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Card(
      margin: const EdgeInsets.only(bottom: 8),
      child: ListTile(
        title: Text(title),
        subtitle: subtitle == null ? null : Text(subtitle!),
        trailing: const Icon(Icons.chevron_right),
        onTap: onTap,
      ),
    );
  }
}
