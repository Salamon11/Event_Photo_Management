import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatNativeDateModule } from '@angular/material/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { EventService } from '../../../core/services/event.service';
import { EventRequest } from '../../../core/models/event.model';

@Component({
  selector: 'app-event-form',
  standalone: true,
  imports: [
    CommonModule, RouterModule, ReactiveFormsModule, MatCardModule, MatFormFieldModule,
    MatInputModule, MatDatepickerModule, MatNativeDateModule, MatButtonModule,
    MatIconModule, MatProgressSpinnerModule
  ],
  templateUrl: './event-form.component.html',
  styleUrl: './event-form.component.scss'
})
export class EventFormComponent implements OnInit {
  form: FormGroup;
  isEditMode = false;
  eventId: string | null = null;
  submitting = false;
  loading = false;
  minDate = new Date();

  constructor(
    private fb: FormBuilder,
    private eventService: EventService,
    private route: ActivatedRoute,
    private router: Router,
    private snackBar: MatSnackBar
  ) {
    this.form = this.fb.group({
      eventName: ['', [Validators.required, Validators.maxLength(150)]],
      description: ['', [Validators.maxLength(2000)]],
      eventDate: [null, [Validators.required]],
      venue: ['', [Validators.required, Validators.maxLength(255)]],
      organizerName: ['', [Validators.required, Validators.maxLength(150)]]
    });
  }

  ngOnInit(): void {
    this.eventId = this.route.snapshot.paramMap.get('id');
    if (this.eventId) {
      this.isEditMode = true;
      this.loading = true;
      this.eventService.getEventById(this.eventId).subscribe({
        next: (event) => {
          this.form.patchValue({
            eventName: event.eventName,
            description: event.description,
            eventDate: new Date(event.eventDate),
            venue: event.venue,
            organizerName: event.organizerName
          });
          this.loading = false;
        },
        error: () => {
          this.snackBar.open('Failed to load event', 'Close', { duration: 3000 });
          this.loading = false;
        }
      });
    }
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting = true;
    const raw = this.form.value;
    const request: EventRequest = {
      eventName: raw.eventName,
      description: raw.description,
      eventDate: this.toIsoDate(raw.eventDate),
      venue: raw.venue,
      organizerName: raw.organizerName
    };

    const action$ = this.isEditMode && this.eventId
      ? this.eventService.updateEvent(this.eventId, request)
      : this.eventService.createEvent(request);

    action$.subscribe({
      next: (event) => {
        this.submitting = false;
        this.snackBar.open(this.isEditMode ? 'Event updated' : 'Event created', 'Close', { duration: 3000 });
        this.router.navigate(['/events', event.eventId]);
      },
      error: () => {
        this.submitting = false;
        this.snackBar.open('Failed to save event. Please check the form and try again.', 'Close', { duration: 4000 });
      }
    });
  }

  private toIsoDate(date: Date): string {
    const d = new Date(date);
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${d.getFullYear()}-${month}-${day}`;
  }
}
